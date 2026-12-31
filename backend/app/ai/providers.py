from __future__ import annotations

import base64
import json
import re
from dataclasses import dataclass
import httpx

from app.config import Settings
from app.middleware.guardrails import DetectedFieldModel, FormAnalysisModel, NormalizedBoxModel

INPUT_KIND_ENUM = [
    "text",
    "number",
    "amount_rupees",
    "ifsc",
    "account_number",
    "date",
    "checkbox",
    "signature",
]

GEMINI_FORM_RESPONSE_SCHEMA: dict[str, object] = {
    "type": "OBJECT",
    "properties": {
        "form_name": {"type": "STRING"},
        "category": {"type": "STRING", "enum": ["BANK", "CAR", "POLICE_STATION"]},
        "total_pages": {"type": "INTEGER"},
        "overall_confidence": {"type": "NUMBER"},
        "needs_rescan": {"type": "BOOLEAN"},
        "source_url": {"type": "STRING", "nullable": True},
        "last_checked_date": {"type": "STRING", "nullable": True},
        "fields": {
            "type": "ARRAY",
            "items": {
                "type": "OBJECT",
                "properties": {
                    "field_id": {"type": "STRING"},
                    "field_name": {"type": "STRING"},
                    "page": {"type": "INTEGER"},
                    "box": {
                        "type": "OBJECT",
                        "properties": {
                            "ymin": {"type": "INTEGER"},
                            "xmin": {"type": "INTEGER"},
                            "ymax": {"type": "INTEGER"},
                            "xmax": {"type": "INTEGER"},
                        },
                        "required": ["ymin", "xmin", "ymax", "xmax"],
                    },
                    "instruction": {"type": "STRING"},
                    "confidence": {"type": "NUMBER"},
                    "input_kind": {"type": "STRING", "enum": INPUT_KIND_ENUM},
                },
                "required": [
                    "field_id",
                    "field_name",
                    "page",
                    "box",
                    "instruction",
                    "confidence",
                    "input_kind",
                ],
            },
        },
    },
    "required": [
        "form_name",
        "category",
        "total_pages",
        "overall_confidence",
        "needs_rescan",
        "fields",
    ],
}

OPENROUTER_FORM_JSON_SCHEMA: dict[str, object] = {
    "name": "form_analysis",
    "strict": True,
    "schema": {
        "type": "object",
        "additionalProperties": False,
        "properties": {
            "form_name": {"type": "string"},
            "category": {"type": "string", "enum": ["BANK", "CAR", "POLICE_STATION"]},
            "total_pages": {"type": "integer"},
            "overall_confidence": {"type": "number"},
            "needs_rescan": {"type": "boolean"},
            "source_url": {"type": ["string", "null"]},
            "last_checked_date": {"type": ["string", "null"]},
            "fields": {
                "type": "array",
                "items": {
                    "type": "object",
                    "additionalProperties": False,
                    "properties": {
                        "field_id": {"type": "string"},
                        "field_name": {"type": "string"},
                        "page": {"type": "integer"},
                        "box": {
                            "type": "object",
                            "additionalProperties": False,
                            "properties": {
                                "ymin": {"type": "integer"},
                                "xmin": {"type": "integer"},
                                "ymax": {"type": "integer"},
                                "xmax": {"type": "integer"},
                            },
                            "required": ["ymin", "xmin", "ymax", "xmax"],
                        },
                        "instruction": {"type": "string"},
                        "confidence": {"type": "number"},
                        "input_kind": {"type": "string", "enum": INPUT_KIND_ENUM},
                    },
                    "required": [
                        "field_id",
                        "field_name",
                        "page",
                        "box",
                        "instruction",
                        "confidence",
                        "input_kind",
                    ],
                },
            },
        },
        "required": [
            "form_name",
            "category",
            "total_pages",
            "overall_confidence",
            "needs_rescan",
            "source_url",
            "last_checked_date",
            "fields",
        ],
    },
}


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
    max_tokens: int = 8192,
    structured_json: bool = False,
) -> dict[str, object]:
    """
    Constructs an OpenRouter payload for z-ai/glm-5.3-flash with explicit
    Zero Data Retention routing and strict JSON Schema when reading forms.
    Omits temperature so all strict ZDR providers (including endpoints without temperature) qualify.
    """
    payload: dict[str, object] = {
        "model": settings.openrouter_backup_model,
        "messages": messages,
        "max_tokens": max_tokens,
    }
    if structured_json:
        payload["response_format"] = {
            "type": "json_schema",
            "json_schema": OPENROUTER_FORM_JSON_SCHEMA,
        }
    if settings.openrouter_enforce_zdr:
        provider_cfg: dict[str, object] = {
            "zdr": True,
            "allow_fallbacks": False,
        }
        if structured_json:
            provider_cfg["require_parameters"] = True
        payload["provider"] = provider_cfg
    return payload


def build_gemini_vision_request_body(
    prompt: str,
    image_bytes_list: list[bytes],
    mime_type: str = "image/jpeg",
    model_name: str = "",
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
    generation_config: dict[str, object] = {
        "responseMimeType": "application/json",
        "responseSchema": GEMINI_FORM_RESPONSE_SCHEMA,
        "maxOutputTokens": 8192,
    }
    # Gemini 3.x / 4.x models recommend leaving temperature unset (default 1.0).
    if model_name.startswith("gemini-2"):
        generation_config["temperature"] = 0.1
    return {
        "contents": [{"role": "user", "parts": parts}],
        "generationConfig": generation_config,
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
    body = build_gemini_vision_request_body(
        prompt,
        image_bytes_list,
        model_name=settings.gemini_vision_model,
    )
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
    structured_json: bool = False,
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
        structured_json=structured_json,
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


def _clamp_int(value: object, low: int, high: int) -> int:
    num = int(round(float(value)))  # type: ignore[arg-type]
    return max(low, min(high, num))


def _clamp_float(value: object, low: float, high: float, default: float) -> float:
    try:
        num = float(value)  # type: ignore[arg-type]
    except (TypeError, ValueError):
        return default
    return max(low, min(high, num))


def parse_validated_form_json(raw_text: str) -> FormAnalysisModel:
    """
    Parses model JSON output tolerantly:
    - Raises ValueError if no valid top-level JSON object or 'fields' list is present (triggers backup model).
    - Clamps out-of-range coordinates/confidences per field or drops only malformed individual fields,
      preserving all valid fields on the form.
    """
    parsed = extract_json_object(raw_text)
    if not isinstance(parsed, dict) or not isinstance(parsed.get("fields"), list):
        raise ValueError("Model output JSON is missing fields list")

    try:
        total_pages = _clamp_int(parsed.get("total_pages", 1), 1, 20)
    except (TypeError, ValueError):
        total_pages = 1

    form_name = str(parsed.get("form_name") or "Paper Form").strip() or "Paper Form"
    category = str(parsed.get("category") or "BANK").strip() or "BANK"
    overall_conf = _clamp_float(parsed.get("overall_confidence", 0.75), 0.0, 1.0, 0.75)
    needs_rescan = bool(parsed.get("needs_rescan", False))
    source_url = parsed.get("source_url")
    source_url_str = str(source_url).strip() if isinstance(source_url, str) and source_url.strip() else None
    last_checked = parsed.get("last_checked_date")
    last_checked_str = str(last_checked).strip() if isinstance(last_checked, str) and last_checked.strip() else None

    valid_fields: list[DetectedFieldModel] = []
    for idx, raw_field in enumerate(parsed["fields"]):
        if not isinstance(raw_field, dict):
            continue
        box_raw = raw_field.get("box")
        field_name = str(raw_field.get("field_name") or "").strip()
        if not field_name or not isinstance(box_raw, dict):
            continue
        try:
            ymin = _clamp_int(box_raw["ymin"], 0, 999)
            xmin = _clamp_int(box_raw["xmin"], 0, 999)
            ymax = _clamp_int(box_raw["ymax"], 1, 1000)
            xmax = _clamp_int(box_raw["xmax"], 1, 1000)
            page = int(raw_field.get("page", 1))
            if page < 1:
                page = 1
            field_id = str(raw_field.get("field_id") or f"f{idx + 1}").strip() or f"f{idx + 1}"
            instruction = str(raw_field.get("instruction") or f"Fill {field_name}.").strip()
            conf = _clamp_float(raw_field.get("confidence", 0.7), 0.0, 1.0, 0.7)
            input_kind = str(raw_field.get("input_kind") or "text").strip() or "text"
            valid_fields.append(
                DetectedFieldModel(
                    field_id=field_id,
                    field_name=field_name,
                    page=page,
                    box=NormalizedBoxModel(ymin=ymin, xmin=xmin, ymax=ymax, xmax=xmax),
                    instruction=instruction,
                    confidence=conf,
                    input_kind=input_kind,
                )
            )
        except Exception:
            # Drop only the corrupted single field; keep all remaining valid blanks.
            continue

    return FormAnalysisModel(
        form_name=form_name,
        category=category,
        total_pages=total_pages,
        overall_confidence=overall_conf,
        fields=valid_fields,
        needs_rescan=needs_rescan,
        source_url=source_url_str,
        last_checked_date=last_checked_str,
    )
