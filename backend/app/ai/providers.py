from __future__ import annotations

from dataclasses import dataclass
from app.config import Settings


@dataclass(frozen=True)
class ProviderEligibility:
    allowed: bool
    reason: str
    provider: str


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
    max_tokens: int = 1200,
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
