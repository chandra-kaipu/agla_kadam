<<<<<<< HEAD
# AglaKadam (FormSaathi)

Production-oriented, voice-first Android assistant helping elderly Indian users (`55+`) complete **Bank**, **RTO (Car)**, and **Police Station** paper forms independently in **Telugu (`te-IN`)**, **Hindi (`hi-IN`)**, and **English (`en-IN`)**.

## Disclaimer
This application is a personal form-filling helper and practice guide. It is **NOT** an official government, RTO, police, or bank application and does **NOT** submit forms, issue loans, or file police FIRs online.

## Workspace Layout
- `android/` — Kotlin, Jetpack Compose (Material 3), MVVM, Room + SQLCipher, DataStore, CameraX + ML Kit Document Scanner (`minSdk 26`, Android 8.0+)
- `backend/` — FastAPI AI & official-source proxy (zero API keys in APK; supports Google AI Studio Gemini models and OpenRouter `z-ai/glm-5.3-flash` with ZDR enforcement)
- `docs/` — Architecture, privacy, Play Data Safety, and release guides

## Delivery Roadmap
1. **Stage 1 (Current):** Project architecture, core domain & safety/privacy policies, Indian amount formatter, light/night theme tokens, encrypted Room + Keystore foundation, Stage 1 launch shell, and FastAPI config/guardrails backend.
2. **Stage 2:** Consent, language onboarding, voice tutorial, and complete layout-matched navigation screens (Home, Bank, Car, Police Station, Settings, Delete My Data, Help, `112` & `1930`).
3. **Stage 3:** ML Kit Document Scanner + CameraX low-RAM fallback, multi-page capture, zoom, on-device Aadhaar/PAN/Account masking, and blank-form check.
4. **Stage 4:** AI form reading pipeline (Gemini + OpenRouter backup), bounding-box validation, confidence checks, and 30-form test harness.
5. **Stage 5:** Voice loop (Gemini Audio/Live + Android STT/TTS fallback), slow letter-by-letter spelling, and giant keypad fallbacks.
6. **Stage 6:** Guided box-by-box "Write-on-Paper" filling flow, Save & Resume, Counter Mode, review, documents, signature & counter guidance.
7. **Stage 7:** Bank services (Deposit cash/cheque, Borrow loan + Indian currency words, Bank Transfer character-by-character Account/IFSC check, Camera Option).
8. **Stage 8:** Car (Learner License + road-sign mock test, Renewal + Age 40+ Form 1A rule, Ownership Transfer) and Police (Lost Item guide, slot-based Written Complaint + localized Noto-font PDF).
9. **Stage 9:** Official source freshness checks, full offline/error/permission recovery with spoken next steps, 30-form report, and elderly user testing protocol.
10. **Stage 10:** Production hardening, signed AAB build, Privacy Policy, Play Data Safety form, and Play Store publishing steps.
=======
# agla_kadam
>>>>>>> 381c6036f98368533c89ee37068ae4dc177535e5
