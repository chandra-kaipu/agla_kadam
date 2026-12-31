from __future__ import annotations

import base64
import json
from typing import Any
from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field

from app.ai.prompts import build_complaint_organizer_prompt, build_form_extraction_prompt
from app.ai.providers import (
    call_gemini_vision,
    call_openrouter_chat,
    check_provider_eligibility,
    parse_validated_form_json,
)
from app.config import Settings
from app.middleware.guardrails import (
    DailyCostTracker,
    FormAnalysisModel,
    SlidingWindowRateLimiter,
    validate_form_analysis_payload,
)
from app.services.official_sources import list_official_sources

settings = Settings.from_env()
rate_limiter = SlidingWindowRateLimiter(max_per_minute=settings.rate_limit_per_minute)
cost_tracker = DailyCostTracker(daily_limit_usd=settings.daily_cost_limit_usd)

app = FastAPI(
    title="AglaKadam Backend Proxy",
    version="1.0.0",
    description="Server-side AI & official-source proxy for FormSaathi / AglaKadam.",
)


class PrivacyCheckRequest(BaseModel):
    provider: str
    is_dummy_form: bool = False


class FormAnalyzeRequest(BaseModel):
    language_code: str = Field(default="en", pattern="^(te|hi|en)$")
    service_hint: str = "BANK_CAMERA"
    ocr_hint: str = ""
    is_dummy_form: bool = False
    pages_base64: list[str] = Field(min_length=1, max_length=6)


class ComplaintOrganizeRequest(BaseModel):
    language_code: str = Field(default="en", pattern="^(te|hi|en)$")
    station_name: str = ""
    applicant_name: str = ""
    applicant_address: str = ""
    incident_date: str = ""
    incident_place: str = ""
    user_spoken_words: str = Field(min_length=5, max_length=4000)
    is_dummy_form: bool = False


class VoiceTurnRequest(BaseModel):
    language_code: str = Field(default="en", pattern="^(te|hi|en)$")
    field_name: str = Field(min_length=1, max_length=120)
    user_transcript: str = Field(min_length=1, max_length=1000)
    is_dummy_form: bool = False


@app.middleware("http")
async def enforce_rate_and_budget(request: Request, call_next):
    if request.url.path != "/health":
        client_ip = request.client.host if request.client else "unknown"
        if not rate_limiter.allow(client_ip):
            return JSONResponse(
                status_code=429,
                content={"detail": "Rate limit exceeded; try again shortly."},
                headers={"Retry-After": "60"},
            )
        if not cost_tracker.can_spend(0.0):
            return JSONResponse(
                status_code=503,
                content={"detail": "Daily AI budget limit reached."},
            )
    return await call_next(request)


@app.get("/health")
def health() -> dict[str, object]:
    return {
        "status": "ok",
        "privacy_tier_mode": settings.privacy_tier_mode,
        "daily_cost_limit_usd": settings.daily_cost_limit_usd,
    }


@app.get("/v1/config")
def public_config() -> dict[str, object]:
    return settings.to_public_config()


@app.get("/v1/official-sources")
def official_sources() -> dict[str, object]:
    return {"sources": list_official_sources()}


@app.post("/v1/privacy/check")
def privacy_gate_check(req: PrivacyCheckRequest) -> dict[str, object]:
    eligibility = check_provider_eligibility(
        settings=settings,
        provider=req.provider,
        is_dummy_form=req.is_dummy_form,
    )
    if not eligibility.allowed:
        raise HTTPException(status_code=403, detail=eligibility.reason)
    return {
        "allowed": True,
        "provider": eligibility.provider,
        "reason": eligibility.reason,
    }


@app.post("/v1/guardrail/validate-response")
def validate_response(payload: dict[str, Any]) -> dict[str, object]:
    try:
        parsed = parse_validated_form_json(json.dumps(payload))
    except Exception as exc:
        raise HTTPException(status_code=422, detail=f"Invalid form analysis object: {exc}") from exc
    sanitized, warnings = validate_form_analysis_payload(parsed)
    return {
        "analysis": sanitized.model_dump(),
        "warnings": warnings,
    }


@app.post("/v1/forms/analyze")
async def analyze_blank_forms(req: FormAnalyzeRequest) -> dict[str, object]:
    decoded_pages: list[bytes] = []
    total_bytes = 0
    for idx, b64 in enumerate(req.pages_base64):
        try:
            raw_bytes = base64.b64decode(b64, validate=True)
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid base64 image on page {idx + 1}") from exc
        total_bytes += len(raw_bytes)
        if total_bytes > settings.max_image_bytes:
            raise HTTPException(status_code=413, detail="Total scanned pages exceed server image limit.")
        decoded_pages.append(raw_bytes)

    prompt = build_form_extraction_prompt(
        language_code=req.language_code,
        service_hint=req.service_hint,
        page_count=len(decoded_pages),
        ocr_hint=req.ocr_hint,
    )

    google_elig = check_provider_eligibility(settings, "google", req.is_dummy_form)
    openrouter_elig = check_provider_eligibility(settings, "openrouter", req.is_dummy_form)
    if not google_elig.allowed and not openrouter_elig.allowed:
        raise HTTPException(
            status_code=403,
            detail=f"No privacy-eligible AI provider ready ({google_elig.reason}; {openrouter_elig.reason}).",
        )

    errors: list[str] = []
    call_result = None
    parsed = None

    if google_elig.allowed:
        try:
            candidate = await call_gemini_vision(settings, prompt, decoded_pages)
            cost_tracker.record_spend(candidate.estimated_cost_usd)
            parsed = parse_validated_form_json(candidate.raw_text)
            call_result = candidate
        except Exception as exc:
            errors.append(f"Primary Gemini error: {exc}")

    if parsed is None and openrouter_elig.allowed:
        try:
            candidate = await call_openrouter_chat(
                settings,
                prompt,
                decoded_pages,
                structured_json=True,
            )
            cost_tracker.record_spend(candidate.estimated_cost_usd)
            parsed = parse_validated_form_json(candidate.raw_text)
            call_result = candidate
        except Exception as exc:
            errors.append(f"Backup OpenRouter error: {exc}")

    if parsed is None or call_result is None:
        raise HTTPException(status_code=502, detail=" ; ".join(errors) or "AI form analysis failed.")

    sanitized, warnings = validate_form_analysis_payload(parsed)
    return {
        "provider_used": call_result.provider,
        "model_used": call_result.model,
        "analysis": sanitized.model_dump(),
        "warnings": warnings,
    }


@app.post("/v1/complaints/organize")
async def organize_complaint(req: ComplaintOrganizeRequest) -> dict[str, object]:
    openrouter_elig = check_provider_eligibility(settings, "openrouter", req.is_dummy_form)
    google_elig = check_provider_eligibility(settings, "google", req.is_dummy_form)

    prompt = build_complaint_organizer_prompt(
        language_code=req.language_code,
        station_name=req.station_name,
        applicant_name=req.applicant_name,
        applicant_address=req.applicant_address,
        incident_date=req.incident_date,
        incident_place=req.incident_place,
        user_spoken_words=req.user_spoken_words,
    )

    if openrouter_elig.allowed:
        try:
            res = await call_openrouter_chat(settings, prompt, image_bytes_list=None)
            cost_tracker.record_spend(res.estimated_cost_usd)
            return {
                "provider_used": res.provider,
                "model_used": res.model,
                "draft_text": res.raw_text.strip(),
            }
        except Exception:
            pass

    if google_elig.allowed:
        try:
            res = await call_gemini_vision(settings, prompt, image_bytes_list=[])
            cost_tracker.record_spend(res.estimated_cost_usd)
            return {
                "provider_used": res.provider,
                "model_used": res.model,
                "draft_text": res.raw_text.strip(),
            }
        except Exception:
            pass

    # Deterministic verbatim slot template when cloud models are unavailable or declined
    station = req.station_name.strip() or "[Police Station Name]"
    name = req.applicant_name.strip() or "[Applicant Name]"
    address = req.applicant_address.strip() or "[Applicant Address]"
    when = req.incident_date.strip() or "[Date]"
    where = req.incident_place.strip() or "[Place]"

    draft = (
        f"To,\n"
        f"The Station House Officer,\n"
        f"{station}\n\n"
        f"Subject: Written Complaint / Information\n\n"
        f"Respected Sir/Madam,\n\n"
        f"I, {name}, residing at {address}, respectfully submit the following facts:\n\n"
        f"Date of incident: {when}\n"
        f"Place of incident: {where}\n\n"
        f"Details in my own words:\n"
        f"{req.user_spoken_words.strip()}\n\n"
        f"Kindly acknowledge receipt of this written application and guide me on the next steps.\n\n"
        f"Yours faithfully,\n"
        f"{name}"
    )
    return {
        "provider_used": "offline_verbatim_template",
        "model_used": "deterministic",
        "draft_text": draft,
    }


@app.post("/v1/voice/turn")
async def voice_turn_confirm(req: VoiceTurnRequest) -> dict[str, object]:
    """
    Normalizes an elderly speaker's transcript for a specific form box and returns
    a calm readback prompt; blocks OTP/PIN/CVV/password fields immediately.
    """
    from app.middleware.guardrails import is_forbidden_credential_field

    if is_forbidden_credential_field(req.field_name):
        raise HTTPException(status_code=403, detail="Forbidden credential field blocked.")

    cleaned = req.user_transcript.strip()
    readback = {
        "te": f"మీరు చెప్పినది: {cleaned}. ఇది సరైనదేనా?",
        "hi": f"आपने कहा: {cleaned}। क्या यह सही है?",
        "en": f"I heard: {cleaned}. Please confirm if this is right.",
    }[req.language_code]

    return {
        "live_audio_model": settings.gemini_live_audio_model,
        "normalized_answer": cleaned,
        "readback_prompt": readback,
    }
