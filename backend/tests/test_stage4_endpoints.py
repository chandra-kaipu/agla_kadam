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

from app.ai.providers import ProviderCallResult
import app.main as main_module
from app.config import Settings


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
