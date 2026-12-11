from __future__ import annotations

import os
from dataclasses import dataclass
from dotenv import load_dotenv

load_dotenv(override=False)


def _parse_bool(value: str | None, default: bool) -> bool:
    if value is None:
        return default
    return value.strip().lower() in {"1", "true", "yes", "on"}


@dataclass(frozen=True)
class Settings:
    """Server-only AI configuration and privacy/cost limits."""

    gemini_api_key: str | None
    gemini_vision_model: str
    gemini_live_audio_model: str
    gemini_paid_tier_confirmed: bool

    openrouter_api_key: str | None
    openrouter_base_url: str
    openrouter_backup_model: str
    openrouter_enforce_zdr: bool

    allow_free_tier_dummy_only: bool
    rate_limit_per_minute: int
    daily_cost_limit_usd: float
    max_image_bytes: int

    @property
    def real_user_data_allowed(self) -> bool:
        """
        Real user data is allowed ONLY when privacy protections are verified:
        - Google AI Studio is on a paid tier (no human review / model training), OR
        - OpenRouter Zero Data Retention (ZDR) is strictly enforced.
        """
        gemini_safe = bool(self.gemini_api_key) and self.gemini_paid_tier_confirmed
        openrouter_safe = bool(self.openrouter_api_key) and self.openrouter_enforce_zdr
        return gemini_safe or openrouter_safe

    @property
    def privacy_tier_mode(self) -> str:
        if self.real_user_data_allowed:
            return "paid_privacy_protected"
        if self.allow_free_tier_dummy_only:
            return "dummy_forms_only"
        return "blocked_unverified_privacy"

    def to_public_config(self) -> dict[str, object]:
        """Returns dynamic model IDs to Android client without ever leaking secrets."""
        return {
            "primary_vision_model": self.gemini_vision_model,
            "live_audio_model": self.gemini_live_audio_model,
            "backup_reasoning_model": self.openrouter_backup_model,
            "openrouter_zdr_enforced": self.openrouter_enforce_zdr,
            "real_user_data_allowed": self.real_user_data_allowed,
        }

    @classmethod
    def from_env(cls) -> "Settings":
        gemini_key = (os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY") or "").strip() or None
        openrouter_key = (os.getenv("OPENROUTER_API_KEY") or "").strip() or None

        return cls(
            gemini_api_key=gemini_key,
            gemini_vision_model=os.getenv("GEMINI_VISION_MODEL", "gemini-3.8-flash").strip(),
            gemini_live_audio_model=os.getenv("GEMINI_LIVE_AUDIO_MODEL", "gemini-4-live").strip(),
            gemini_paid_tier_confirmed=_parse_bool(os.getenv("GEMINI_PAID_TIER_CONFIRMED"), False),
            openrouter_api_key=openrouter_key,
            openrouter_base_url=os.getenv("OPENROUTER_BASE_URL", "https://openrouter.ai/api/v1").rstrip("/"),
            openrouter_backup_model=os.getenv("OPENROUTER_BACKUP_MODEL", "z-ai/glm-5.3-flash").strip(),
            openrouter_enforce_zdr=_parse_bool(os.getenv("OPENROUTER_ENFORCE_ZDR"), True),
            allow_free_tier_dummy_only=_parse_bool(os.getenv("ALLOW_FREE_TIER_DUMMY_ONLY"), True),
            rate_limit_per_minute=max(1, int(os.getenv("RATE_LIMIT_PER_MINUTE", "20"))),
            daily_cost_limit_usd=max(0.0, float(os.getenv("DAILY_COST_LIMIT_USD", "5.0"))),
            max_image_bytes=max(1024, int(os.getenv("MAX_IMAGE_BYTES", str(8 * 1024 * 1024)))),
        )
