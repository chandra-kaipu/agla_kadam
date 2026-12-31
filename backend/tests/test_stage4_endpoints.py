import base64
import json
import sys
import unittest
from pathlib import Path
from unittest.mock import AsyncMock, patch

from fastapi.testclient import TestClient

BACKEND_ROOT = Path(__file__).resolve().parents[1]
if str(BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(BACKEND_ROOT))

from app.ai.prompts import build_form_extraction_prompt
from app.ai.providers import (
    ProviderCallResult,
    build_gemini_vision_request_body,
    build_openrouter_request_body,
    parse_validated_form_json,
)
import app.main as main_module
from app.config import Settings
from app.middleware.guardrails import DailyCostTracker, SlidingWindowRateLimiter


class Stage4EndpointTests(unittest.TestCase):
    def setUp(self) -> None:
        self.client = TestClient(main_module.app)
        self.sample_b64 = base64.b64encode(b"fake-jpeg-bytes").decode("ascii")

    def test_official_sources_endpoint_returns_verified_gov_domains(self) -> None:
        resp = self.client.get("/v1/official-sources")
        self.assertEqual(resp.status_code, 200)
        sources = resp.json()["sources"]
        self.assertGreaterEqual(len(sources), 8)
        for src in sources:
            self.assertTrue(src["url"].startswith("https://"))
            self.assertIn("2026-12-10", src["last_checked_date"])

    def test_analyze_blocks_real_data_on_free_tier_without_paid_or_zdr(self) -> None:
        free_settings = Settings(
            gemini_api_key="dummy-key",
            gemini_vision_model="gemini-3.8-flash",
            gemini_live_audio_model="gemini-4-live",
            gemini_paid_tier_confirmed=False,
            openrouter_api_key=None,
            openrouter_base_url="https://openrouter.ai/api/v1",
            openrouter_backup_model="z-ai/glm-5.3-flash",
            openrouter_enforce_zdr=True,
            allow_free_tier_dummy_only=True,
            rate_limit_per_minute=20,
            daily_cost_limit_usd=5.0,
            max_image_bytes=8388608,
        )
        with patch.object(main_module, "settings", free_settings):
            resp = self.client.post(
                "/v1/forms/analyze",
                json={
                    "language_code": "en",
                    "service_hint": "BANK_DEPOSIT",
                    "is_dummy_form": False,
                    "pages_base64": [self.sample_b64],
                },
            )
            self.assertEqual(resp.status_code, 403)

    def test_analyze_falls_back_from_gemini_to_openrouter_and_filters_otp(self) -> None:
        paid_settings = Settings(
            gemini_api_key="gem-key",
            gemini_vision_model="gemini-3.8-flash",
            gemini_live_audio_model="gemini-4-live",
            gemini_paid_tier_confirmed=True,
            openrouter_api_key="or-key",
            openrouter_base_url="https://openrouter.ai/api/v1",
            openrouter_backup_model="z-ai/glm-5.3-flash",
            openrouter_enforce_zdr=True,
            allow_free_tier_dummy_only=True,
            rate_limit_per_minute=20,
            daily_cost_limit_usd=5.0,
            max_image_bytes=8388608,
        )
        backup_json = json.dumps(
            {
                "form_name": "Deposit Slip",
                "category": "BANK",
                "total_pages": 1,
                "overall_confidence": 0.90,
                "needs_rescan": False,
                "fields": [
                    {
                        "field_id": "f1",
                        "field_name": "Full Name",
                        "page": 1,
                        "box": {"ymin": 100, "xmin": 100, "ymax": 180, "xmax": 700},
                        "instruction": "Write your name.",
                        "confidence": 0.92,
                        "input_kind": "text",
                    },
                    {
                        "field_id": "f2",
                        "field_name": "Enter OTP",
                        "page": 1,
                        "box": {"ymin": 200, "xmin": 100, "ymax": 280, "xmax": 700},
                        "instruction": "Enter OTP code.",
                        "confidence": 0.92,
                        "input_kind": "number",
                    },
                ],
            }
        )
        with (
            patch.object(main_module, "settings", paid_settings),
            patch.object(main_module, "call_gemini_vision", new=AsyncMock(side_effect=RuntimeError("503"))),
            patch.object(
                main_module,
                "call_openrouter_chat",
                new=AsyncMock(
                    return_value=ProviderCallResult(
                        provider="openrouter",
                        model="z-ai/glm-5.3-flash",
                        raw_text=backup_json,
                        estimated_cost_usd=0.0005,
                    )
                ),
            ),
        ):
            resp = self.client.post(
                "/v1/forms/analyze",
                json={
                    "language_code": "te",
                    "service_hint": "BANK_DEPOSIT",
                    "is_dummy_form": False,
                    "pages_base64": [self.sample_b64],
                },
            )
            self.assertEqual(resp.status_code, 200)
            body = resp.json()
            self.assertEqual(body["provider_used"], "openrouter")
            self.assertEqual(len(body["analysis"]["fields"]), 1)
            self.assertEqual(body["analysis"]["fields"][0]["field_name"], "Full Name")
            self.assertTrue(any("OTP" in w for w in body["warnings"]))

    def test_complaint_organize_deterministic_verbatim_fallback(self) -> None:
        resp = self.client.post(
            "/v1/complaints/organize",
            json={
                "language_code": "en",
                "station_name": "Madhapur Police Station",
                "applicant_name": "Ramesh Rao",
                "applicant_address": "12 Jubilee Hills",
                "incident_date": "16/12/2026",
                "incident_place": "Bus Stop",
                "user_spoken_words": "My brown wallet fell near the bus stop at 10 AM.",
                "is_dummy_form": True,
            },
        )
        self.assertEqual(resp.status_code, 200)
        draft = resp.json()["draft_text"]
        self.assertIn("Madhapur Police Station", draft)
        self.assertIn("My brown wallet fell near the bus stop at 10 AM.", draft)

    def test_voice_turn_blocks_credentials_and_returns_localized_readback(self) -> None:
        blocked = self.client.post(
            "/v1/voice/turn",
            json={
                "language_code": "hi",
                "field_name": "ATM PIN",
                "user_transcript": "1234",
            },
        )
        self.assertEqual(blocked.status_code, 403)

        blocked_sec = self.client.post(
            "/v1/voice/turn",
            json={
                "language_code": "en",
                "field_name": "Security Code",
                "user_transcript": "999",
            },
        )
        self.assertEqual(blocked_sec.status_code, 403)

        pin_code_ok = self.client.post(
            "/v1/voice/turn",
            json={
                "language_code": "en",
                "field_name": "Pin-Code",
                "user_transcript": "500081",
            },
        )
        self.assertEqual(pin_code_ok.status_code, 200)

    def test_rate_limit_429_and_budget_503_return_proper_http_status(self) -> None:
        tight_limiter = SlidingWindowRateLimiter(max_per_minute=2)
        with (
            patch.object(main_module, "rate_limiter", tight_limiter),
            patch.object(main_module, "cost_tracker", DailyCostTracker(daily_limit_usd=5.0)),
        ):
            self.assertEqual(self.client.get("/v1/config").status_code, 200)
            self.assertEqual(self.client.get("/v1/config").status_code, 200)
            limited = self.client.get("/v1/config")
            self.assertEqual(limited.status_code, 429)

        exhausted_tracker = DailyCostTracker(daily_limit_usd=1.0)
        exhausted_tracker.record_spend(1.5)
        with (
            patch.object(main_module, "rate_limiter", SlidingWindowRateLimiter(max_per_minute=20)),
            patch.object(main_module, "cost_tracker", exhausted_tracker),
        ):
            budget_resp = self.client.get("/v1/config")
            self.assertEqual(budget_resp.status_code, 503)

    def test_free_tier_gemini_allows_only_dummy_form_and_blocks_real_form(self) -> None:
        free_gemini_settings = Settings(
            gemini_api_key="free-key",
            gemini_vision_model="gemini-3.8-flash",
            gemini_live_audio_model="gemini-4-live",
            gemini_paid_tier_confirmed=False,
            openrouter_api_key=None,
            openrouter_base_url="https://openrouter.ai/api/v1",
            openrouter_backup_model="z-ai/glm-5.3-flash",
            openrouter_enforce_zdr=True,
            allow_free_tier_dummy_only=True,
            rate_limit_per_minute=20,
            daily_cost_limit_usd=5.0,
            max_image_bytes=8388608,
        )
        ok_json = json.dumps(
            {
                "form_name": "Practice Deposit Slip",
                "category": "BANK_DEPOSIT",
                "total_pages": 1,
                "overall_confidence": 0.94,
                "needs_rescan": False,
                "fields": [
                    {
                        "field_id": "f1",
                        "field_name": "Date",
                        "page": 1,
                        "box": {"ymin": 100, "xmin": 100, "ymax": 160, "xmax": 500},
                        "instruction": "Write today date.",
                        "confidence": 0.95,
                        "input_kind": "date",
                    }
                ],
            }
        )
        with (
            patch.object(main_module, "settings", free_gemini_settings),
            patch.object(
                main_module,
                "call_gemini_vision",
                new=AsyncMock(
                    return_value=ProviderCallResult(
                        provider="google",
                        model="gemini-3.8-flash",
                        raw_text=ok_json,
                        estimated_cost_usd=0.001,
                    )
                ),
            ),
        ):
            real_blocked = self.client.post(
                "/v1/forms/analyze",
                json={
                    "language_code": "en",
                    "service_hint": "BANK_DEPOSIT",
                    "is_dummy_form": False,
                    "pages_base64": [self.sample_b64],
                },
            )
            self.assertEqual(real_blocked.status_code, 403)

            dummy_allowed = self.client.post(
                "/v1/forms/analyze",
                json={
                    "language_code": "en",
                    "service_hint": "BANK_DEPOSIT",
                    "is_dummy_form": True,
                    "pages_base64": [self.sample_b64],
                },
            )
            self.assertEqual(dummy_allowed.status_code, 200)
            self.assertEqual(len(dummy_allowed.json()["analysis"]["fields"]), 1)

    def test_gemini_unreadable_json_fails_over_to_openrouter_backup(self) -> None:
        paid_settings = Settings(
            gemini_api_key="gem-key",
            gemini_vision_model="gemini-3.8-flash",
            gemini_live_audio_model="gemini-4-live",
            gemini_paid_tier_confirmed=True,
            openrouter_api_key="or-key",
            openrouter_base_url="https://openrouter.ai/api/v1",
            openrouter_backup_model="z-ai/glm-5.3-flash",
            openrouter_enforce_zdr=True,
            allow_free_tier_dummy_only=True,
            rate_limit_per_minute=20,
            daily_cost_limit_usd=5.0,
            max_image_bytes=8388608,
        )
        valid_backup = json.dumps(
            {
                "form_name": "Account Slip",
                "category": "BANK",
                "total_pages": 1,
                "overall_confidence": 0.91,
                "needs_rescan": False,
                "source_url": None,
                "last_checked_date": None,
                "fields": [
                    {
                        "field_id": "f1",
                        "field_name": "Account Type (Savings / Current tick box)",
                        "page": 1,
                        "box": {"ymin": 100, "xmin": 100, "ymax": 150, "xmax": 400},
                        "instruction": "Tick Savings or Current.",
                        "confidence": 0.90,
                        "input_kind": "checkbox",
                    },
                    {
                        "field_id": "f2",
                        "field_name": "Signature",
                        "page": 1,
                        "box": {"ymin": 800, "xmin": 500, "ymax": 900, "xmax": 900},
                        "instruction": "Sign at counter.",
                        "confidence": 0.95,
                        "input_kind": "signature",
                    },
                ],
            }
        )
        with (
            patch.object(main_module, "settings", paid_settings),
            patch.object(
                main_module,
                "call_gemini_vision",
                new=AsyncMock(
                    return_value=ProviderCallResult(
                        provider="google",
                        model="gemini-3.8-flash",
                        raw_text="Here is your form: { broken truncated json",
                        estimated_cost_usd=0.001,
                    )
                ),
            ),
            patch.object(
                main_module,
                "call_openrouter_chat",
                new=AsyncMock(
                    return_value=ProviderCallResult(
                        provider="openrouter",
                        model="z-ai/glm-5.3-flash",
                        raw_text=valid_backup,
                        estimated_cost_usd=0.0005,
                    )
                ),
            ),
        ):
            resp = self.client.post(
                "/v1/forms/analyze",
                json={
                    "language_code": "en",
                    "service_hint": "BANK_DEPOSIT",
                    "is_dummy_form": False,
                    "pages_base64": [self.sample_b64],
                },
            )
            self.assertEqual(resp.status_code, 200)
            body = resp.json()
            self.assertEqual(body["provider_used"], "openrouter")
            self.assertEqual(
                [f["input_kind"] for f in body["analysis"]["fields"]],
                ["checkbox", "signature"],
            )

    def test_bad_field_is_clamped_or_dropped_without_rejecting_whole_form(self) -> None:
        raw_payload = {
            "form_name": "Edge Case Form",
            "category": "BANK",
            "total_pages": 1,
            "overall_confidence": 1.35,
            "needs_rescan": False,
            "fields": [
                {
                    "field_id": "f1",
                    "field_name": "Full Name",
                    "page": 1,
                    "box": {"ymin": 100, "xmin": 50, "ymax": 160, "xmax": 500},
                    "instruction": "Write full name.",
                    "confidence": 0.92,
                    "input_kind": "text",
                },
                {
                    "field_id": "f2",
                    "field_name": "Overflow Box",
                    "page": 1,
                    "box": {"ymin": -12, "xmin": -4, "ymax": 250, "xmax": 1030},
                    "instruction": "Clamp box inside 0..1000.",
                    "confidence": 1.8,
                    "input_kind": "text",
                },
                {
                    "field_id": "f3",
                    "field_name": "Inverted Box",
                    "page": 1,
                    "box": {"ymin": 600, "xmin": 100, "ymax": 200, "xmax": 500},
                    "instruction": "Bad inverted box.",
                    "confidence": 0.9,
                    "input_kind": "text",
                },
                {
                    "field_id": "f4",
                    "field_name": "Malformed Box",
                    "page": 1,
                    "box": "not-a-dict",
                    "instruction": "Bad structure.",
                    "confidence": 0.9,
                },
                {
                    "field_id": "f5",
                    "field_name": "Signature",
                    "page": 1,
                    "box": {"ymin": 800, "xmin": 100, "ymax": 890, "xmax": 500},
                    "instruction": "Sign at counter.",
                    "confidence": 0.94,
                    "input_kind": "signature",
                },
            ],
        }
        resp = self.client.post("/v1/guardrail/validate-response", json=raw_payload)
        self.assertEqual(resp.status_code, 200)
        analysis = resp.json()["analysis"]
        self.assertEqual(analysis["overall_confidence"], 1.0)
        self.assertEqual([f["field_id"] for f in analysis["fields"]], ["f1", "f2", "f5"])
        self.assertEqual(analysis["fields"][1]["box"], {"ymin": 0, "xmin": 0, "ymax": 250, "xmax": 1000})
        self.assertEqual(analysis["fields"][1]["confidence"], 1.0)

    def test_gemini3_omits_temperature_and_openrouter_uses_strict_schema_and_higher_max_tokens(self) -> None:
        gemini_body = build_gemini_vision_request_body("Read form", [b"abc"], model_name="gemini-3.8-flash")
        gen_cfg = gemini_body["generationConfig"]
        self.assertNotIn("temperature", gen_cfg)
        self.assertEqual(gen_cfg["responseMimeType"], "application/json")
        self.assertIn("responseSchema", gen_cfg)
        self.assertGreaterEqual(gen_cfg["maxOutputTokens"], 8192)
        item_kinds = gen_cfg["responseSchema"]["properties"]["fields"]["items"]["properties"]["input_kind"]["enum"]
        self.assertIn("checkbox", item_kinds)
        self.assertIn("signature", item_kinds)

        settings = Settings.from_env()
        or_body = build_openrouter_request_body(settings, [{"role": "user", "content": "hi"}], structured_json=True)
        self.assertGreaterEqual(or_body["max_tokens"], 8192)
        self.assertNotIn("temperature", or_body)
        self.assertEqual(or_body["response_format"]["type"], "json_schema")
        self.assertTrue(or_body["response_format"]["json_schema"]["strict"])
        self.assertTrue(or_body["provider"]["zdr"])
        self.assertTrue(or_body["provider"]["require_parameters"])

        prompt = build_form_extraction_prompt("te", "BANK_DEPOSIT", 2)
        self.assertIn("TOP TO BOTTOM, LEFT TO RIGHT", prompt)
        self.assertIn("checkbox", prompt.lower())
        self.assertIn("signature", prompt.lower())

        ok = self.client.post(
            "/v1/voice/turn",
            json={
                "language_code": "te",
                "field_name": "Full Name",
                "user_transcript": "Ramesh Kumar",
            },
        )
        self.assertEqual(ok.status_code, 200)
        self.assertEqual(ok.json()["live_audio_model"], "gemini-4-live")
        self.assertIn("Ramesh Kumar", ok.json()["readback_prompt"])


if __name__ == "__main__":
    unittest.main()
