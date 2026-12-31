from __future__ import annotations

import base64
import json
import re
from dataclasses import dataclass
import httpx

from app.config import Settings
from app.middleware.guardrails import FormAnalysisModel


@dataclass(frozen=True)
class ProviderEligibility:
    allowed: bool
    reason: str
    provider: str


@dataclass(frozen=True)
class ProviderCallResult:
    provider: str
    model: str
    raw_text: str
    estimated_cost_usd: float


def check_provider_eligibility(
    settings: Settings,
    provider: str,
    is_dummy_form: bool,
) -> ProviderEligibility:
    """
    Enforces Section 5 privacy rule:
    - Real user data requires paid Google AI Studio tier or OpenRouter ZDR=true.
    - Free tier may only process dummy sample forms when ALLOW_FREE_TIER_DUMMY_ONLY=true.
    """
    normalized = provider.lower().strip()
    if normalized == "google":
        if not settings.gemini_api_key:
            return ProviderEligibility(False, "GEMINI_API_KEY not configured", "google")
        if settings.gemini_paid_tier_confirmed:
            return ProviderEligibility(True, "Paid tier confirmed", "google")
        if is_dummy_form and settings.allow_free_tier_dummy_only:
            return ProviderEligibility(True, "Dummy form allowed on free tier", "google")
        return ProviderEligibility(
            False,
            "Real user data blocked on Google free tier; confirm paid billing first",
            "google",
        )

    if normalized == "openrouter":
        if not settings.openrouter_api_key:
            return ProviderEligibility(False, "OPENROUTER_API_KEY not configured", "openrouter")
        if settings.openrouter_enforce_zdr:
            return ProviderEligibility(True, "OpenRouter ZDR enforced", "openrouter")
        if is_dummy_form and settings.allow_free_tier_dummy_only:
            return ProviderEligibility(True, "Dummy form allowed without ZDR", "openrouter")
        return ProviderEligibility(
            False,
            "Real user data blocked unless OPENROUTER_ENFORCE_ZDR=true",
            "openrouter",
        )

    return ProviderEligibility(False, f"Unsupported provider: {provider}", normalized)


def build_openrouter_request_body(
    settings: Settings,
    messages: list[dict[str, object]],
    max_tokens: int = 1600,
) -> dict[str, object]:
    """
    Constructs an OpenRouter payload for z-ai/glm-5.3-flash (returns text only)
    with explicit Zero Data Retention routing when enabled.
    """
    payload: dict[str, object] = {
        "model": settings.openrouter_backup_model,
        "messages": messages,
        "max_tokens": max_tokens,
        "temperature": 0.1,
    }
    if settings.openrouter_enforce_zdr:
        payload["provider"] = {
            "zdr": True,
            "allow_fallbacks": False,
        }
    return payload


def build_gemini_vision_request_body(
    prompt: str,
    image_bytes_list: list[bytes],
    mime_type: str = "image/jpeg",
) -> dict[str, object]:
    parts: list[dict[str, object]] = [{"text": prompt}]
    for img_bytes in image_bytes_list:
        parts.append(
            {
                "inline_data": {
                    "mime_type": mime_type,
                    "data": base64.b64encode(img_bytes).decode("ascii"),
                }
            }
        )
    return {
        "contents": [{"role": "user", "parts": parts}],
        "generationConfig": {
            "temperature": 0.1,
            "responseMimeType": "application/json",
        },
    }


def extract_json_object(raw_text: str) -> dict[str, object]:
    cleaned = raw_text.strip()
    cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
    cleaned = re.sub(r"\s*```$", "", cleaned)
    start = cleaned.find("{")
    end = cleaned.rfind("}")
    if start == -1 or end == -1 or end <= start:
        raise ValueError("Model output did not contain a JSON object")
    return json.loads(cleaned[start : end + 1])


async def call_gemini_vision(
    settings: Settings,
    prompt: str,
    image_bytes_list: list[bytes],
    timeout_s: float = 25.0,
) -> ProviderCallResult:
    if not settings.gemini_api_key:
        raise RuntimeError("GEMINI_API_KEY not configured")
    url = (
        f"https://generativelanguage.googleapis.com/v1beta/models/"
        f"{settings.gemini_vision_model}:generateContent"
    )
    body = build_gemini_vision_request_body(prompt, image_bytes_list)
    headers = {"x-goog-api-key": settings.gemini_api_key}
    async with httpx.AsyncClient(timeout=timeout_s) as client:
        resp = await client.post(url, json=body, headers=headers)
        resp.raise_for_status()
        data = resp.json()

    candidates = data.get("candidates") or []
    if not candidates:
        raise RuntimeError("Gemini returned empty candidates")
    parts = candidates[0].get("content", {}).get("parts", [])
    text = "".join(part.get("text", "") for part in parts if isinstance(part, dict))
    usage = data.get("usageMetadata", {})
    in_tok = int(usage.get("promptTokenCount", 1200))
    out_tok = int(usage.get("candidatesTokenCount", 600))
    est_cost = (in_tok * 1.50 + out_tok * 7.50) / 1_000_000.0
    return ProviderCallResult(
        provider="google",
        model=settings.gemini_vision_model,
        raw_text=text,
        estimated_cost_usd=est_cost,
    )


async def call_openrouter_chat(
    settings: Settings,
    prompt: str,
    image_bytes_list: list[bytes] | None = None,
    timeout_s: float = 25.0,
) -> ProviderCallResult:
    if not settings.openrouter_api_key:
        raise RuntimeError("OPENROUTER_API_KEY not configured")
    content: list[dict[str, object]] = [{"type": "text", "text": prompt}]
    for img_bytes in image_bytes_list or []:
        b64 = base64.b64encode(img_bytes).decode("ascii")
        content.append(
            {
                "type": "image_url",
                "image_url": {"url": f"data:image/jpeg;base64,{b64}"},
            }
        )
    body = build_openrouter_request_body(
        settings=settings,
        messages=[{"role": "user", "content": content}],
    )
    headers = {
        "Authorization": f"Bearer {settings.openrouter_api_key}",
        "Content-Type": "application/json",
        "X-Title": "FormSaathi-AglaKadam",
    }
    url = f"{settings.openrouter_base_url}/chat/completions"
    async with httpx.AsyncClient(timeout=timeout_s) as client:
        resp = await client.post(url, json=body, headers=headers)
        resp.raise_for_status()
        data = resp.json()

    choices = data.get("choices") or []
    if not choices:
        raise RuntimeError("OpenRouter returned empty choices")
    msg_content = choices[0].get("message", {}).get("content", "")
    if isinstance(msg_content, list):
        msg_content = "".join(
            item.get("text", "") for item in msg_content if isinstance(item, dict)
        )
    usage = data.get("usage", {})
    in_tok = int(usage.get("prompt_tokens", 1200))
    out_tok = int(usage.get("completion_tokens", 600))
    est_cost = (in_tok * 0.12 + out_tok * 0.42) / 1_000_000.0
    return ProviderCallResult(
        provider="openrouter",
        model=settings.openrouter_backup_model,
        raw_text=str(msg_content),
        estimated_cost_usd=est_cost,
    )


def parse_validated_form_json(raw_text: str) -> FormAnalysisModel:
    parsed = extract_json_object(raw_text)
    return FormAnalysisModel.model_validate(parsed)
