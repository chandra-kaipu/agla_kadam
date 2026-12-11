from __future__ import annotations

from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel

from app.ai.providers import check_provider_eligibility
from app.config import Settings
from app.middleware.guardrails import (
    DailyCostTracker,
    FormAnalysisModel,
    SlidingWindowRateLimiter,
    validate_form_analysis_payload,
)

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


@app.middleware("http")
async def enforce_rate_and_budget(request: Request, call_next):
    if request.url.path != "/health":
        client_ip = request.client.host if request.client else "unknown"
        if not rate_limiter.allow(client_ip):
            raise HTTPException(status_code=429, detail="Rate limit exceeded; try again shortly.")
        if not cost_tracker.can_spend(0.0):
            raise HTTPException(status_code=503, detail="Daily AI budget limit reached.")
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
def validate_response(payload: FormAnalysisModel) -> dict[str, object]:
    sanitized, warnings = validate_form_analysis_payload(payload)
    return {
        "analysis": sanitized.model_dump(),
        "warnings": warnings,
    }
