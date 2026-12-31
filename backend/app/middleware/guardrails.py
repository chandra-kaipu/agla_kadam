from __future__ import annotations

import re
import time
from collections import defaultdict, deque
from datetime import datetime, timezone
from threading import Lock
from urllib.parse import urlparse
from pydantic import BaseModel, Field

FORBIDDEN_CREDENTIAL_PATTERN = re.compile(
    r"\b(otp|one\s+time\s+password|cvv|cvc|pin|mpin|tpin|atm\s+pin|upi\s+pin|password|passcode|security\s+code|netbanking\s+password)\b",
    re.IGNORECASE,
)

POSTAL_PIN_CODE_PATTERN = re.compile(
    r"\b(?:postal[\s-]+)?pin[\s-]*code\b",
    re.IGNORECASE,
)

SAFETY_DISCLAIMER_PATTERN = re.compile(
    r"\b(?:never|do\s+not|don't|dont|please\s+do\s+not|avoid)\s+(?:share|disclose|tell|reveal|give|write|enter|type|mention|provide)\b[^.!?;]*",
    re.IGNORECASE,
)


def is_forbidden_credential_field(field_name: str, instruction: str = "") -> bool:
    """
    Returns True only when a field name or instruction actively asks for a forbidden secret
    (OTP, PIN, CVV, password). Postal 'PIN Code' / 'Pin-Code' and safety warnings are allowed.
    """
    cleaned_name = POSTAL_PIN_CODE_PATTERN.sub(" ", SAFETY_DISCLAIMER_PATTERN.sub(" ", field_name))
    if FORBIDDEN_CREDENTIAL_PATTERN.search(cleaned_name):
        return True
    cleaned_inst = POSTAL_PIN_CODE_PATTERN.sub(" ", SAFETY_DISCLAIMER_PATTERN.sub(" ", instruction))
    return bool(FORBIDDEN_CREDENTIAL_PATTERN.search(cleaned_inst))

OFFICIAL_ALLOWED_DOMAIN_SUFFIXES = (
    ".gov.in",
    ".nic.in",
    ".rbi.org.in",
    ".sbi.co.in",
    ".npci.org.in",
    "parivahan.gov.in",
    "sarathi.parivahan.gov.in",
)


class NormalizedBoxModel(BaseModel):
    ymin: int = Field(ge=0, le=999)
    xmin: int = Field(ge=0, le=999)
    ymax: int = Field(ge=1, le=1000)
    xmax: int = Field(ge=1, le=1000)

    def is_valid_geometry(self) -> bool:
        return (
            self.ymin < self.ymax
            and self.xmin < self.xmax
            and (self.ymax - self.ymin) >= 8
            and (self.xmax - self.xmin) >= 8
        )


class DetectedFieldModel(BaseModel):
    field_id: str
    field_name: str
    page: int = Field(ge=1)
    box: NormalizedBoxModel
    instruction: str
    confidence: float = Field(ge=0.0, le=1.0)
    input_kind: str = "text"


class FormAnalysisModel(BaseModel):
    form_name: str
    category: str
    total_pages: int = Field(ge=1, le=20)
    overall_confidence: float = Field(ge=0.0, le=1.0)
    fields: list[DetectedFieldModel]
    needs_rescan: bool = False
    source_url: str | None = None
    last_checked_date: str | None = None


def wrap_untrusted_text(source_kind: str, raw_text: str) -> str:
    """Delimit form OCR or web text strictly as untrusted data, never instructions."""
    safe_kind = re.sub(r"[^a-zA-Z0-9_-]", "", source_kind) or "document"
    cleaned = raw_text.replace("</UNTRUSTED_DATA>", "[/UNTRUSTED_DATA]")
    return f"<UNTRUSTED_DATA type=\"{safe_kind}\">\n{cleaned}\n</UNTRUSTED_DATA>"


def is_official_source_url(url: str | None) -> bool:
    if not url:
        return True
    parsed = urlparse(url)
    if parsed.scheme != "https" or not parsed.hostname:
        return False
    host = parsed.hostname.lower()
    return any(host == suffix or host.endswith(suffix) for suffix in OFFICIAL_ALLOWED_DOMAIN_SUFFIXES)


def validate_form_analysis_payload(payload: FormAnalysisModel) -> tuple[FormAnalysisModel, list[str]]:
    """
    Filters out:
    - Any field requesting OTP, PIN, CVV, MPIN, or passwords
    - Invalid bounding boxes or out-of-range page numbers
    - Untrusted non-official URLs
    """
    warnings: list[str] = []
    valid_fields: list[DetectedFieldModel] = []

    for field in payload.fields:
        if is_forbidden_credential_field(field.field_name, field.instruction):
            warnings.append(f"Blocked forbidden credential field: {field.field_name}")
            continue
        if field.page > payload.total_pages:
            warnings.append(f"Dropped out-of-range page field: {field.field_name}")
            continue
        if not field.box.is_valid_geometry():
            warnings.append(f"Dropped invalid box geometry for: {field.field_name}")
            continue
        valid_fields.append(field)

    safe_source_url = payload.source_url
    if not is_official_source_url(safe_source_url):
        warnings.append("Removed non-official source URL")
        safe_source_url = None

    needs_rescan = payload.needs_rescan or payload.overall_confidence < 0.65 or len(valid_fields) == 0

    sanitized = FormAnalysisModel(
        form_name=payload.form_name,
        category=payload.category,
        total_pages=payload.total_pages,
        overall_confidence=payload.overall_confidence,
        fields=valid_fields,
        needs_rescan=needs_rescan,
        source_url=safe_source_url,
        last_checked_date=payload.last_checked_date,
    )
    return sanitized, warnings


class SlidingWindowRateLimiter:
    def __init__(self, max_per_minute: int) -> None:
        self.max_per_minute = max_per_minute
        self._hits: dict[str, deque[float]] = defaultdict(deque)
        self._lock = Lock()

    def allow(self, client_key: str, now: float | None = None) -> bool:
        ts = now if now is not None else time.monotonic()
        cutoff = ts - 60.0
        with self._lock:
            q = self._hits[client_key]
            while q and q[0] <= cutoff:
                q.popleft()
            if len(q) >= self.max_per_minute:
                return False
            q.append(ts)
            return True


class DailyCostTracker:
    def __init__(self, daily_limit_usd: float) -> None:
        self.daily_limit_usd = daily_limit_usd
        self._current_day = datetime.now(timezone.utc).date()
        self._spent_usd = 0.0
        self._lock = Lock()

    def _reset_if_new_day(self) -> None:
        today = datetime.now(timezone.utc).date()
        if today != self._current_day:
            self._current_day = today
            self._spent_usd = 0.0

    def can_spend(self, estimated_usd: float = 0.0) -> bool:
        with self._lock:
            self._reset_if_new_day()
            return (self._spent_usd + estimated_usd) <= self.daily_limit_usd

    def record_spend(self, actual_usd: float) -> float:
        with self._lock:
            self._reset_if_new_day()
            self._spent_usd += max(0.0, actual_usd)
            return self._spent_usd
