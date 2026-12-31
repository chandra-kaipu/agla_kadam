# AglaKadam (FormSaathi)

Production-ready, voice-first Android assistant helping elderly Indian users (`55+`) complete **Bank**, **RTO (Car)**, and **Police Station** paper forms independently in **Telugu (`te-IN`)**, **Hindi (`hi-IN`)**, and **English (`en-IN`)**.

## Disclaimer
This application is a personal paper-form helper and practice guide. It is **NOT** an official government, RTO, police, or bank application and does **NOT** submit forms, issue loans, or file police FIRs online.

## Workspace Layout
- `android/` — Kotlin, Jetpack Compose (Material 3), MVVM, Room + SQLCipher, DataStore, CameraX + ML Kit Document Scanner + ML Kit OCR, Android `PdfDocument` (`minSdk 26`, Android 8.0+)
- `backend/` — FastAPI AI & official-source proxy (zero API keys in APK; Google AI Studio Gemini primary + OpenRouter `z-ai/glm-5.3-flash` with `zdr=true` backup)
- `backend/eval/` — Automated 30-form accuracy & guardrail evaluation harness
- `docs/` — Architecture, Local Setup & USB Testing Guide, 30-form evaluation report, elderly UAT guide, Privacy Policy, Play Data Safety, and Signed AAB Publishing Guide

## Scan-to-Review Flow & Hardening Highlights (Stages 0–8)
- **Stage 0–2 (Checking & Auto-Advance):** Debug `ScanFlow` logging (`BuildConfig.DEBUG`-gated, never logs images/OCR/answers), explicit *"Checking your paper..."* spoken indicator, non-blocking *"Is this paper blank?"* confirmation for ink/blue-printed forms (while hard-blocking Aadhaar/PAN ID cards), and cancellable single-page countdown (`ScanFlowCoordinator`) into *"Reading your form..."*.
- **Stage 3–4 (Backend Connection & Reliable Reading):** Configurable URLs via `local.properties` (`aglakadam.debugBackendUrl`) and `-Paglakadam.releaseBackendUrl` (release build rejects placeholder HTTP/example URLs), exclusive `is_dummy_form = true` practice-slip gate, proper `429`/`503` rate-limit statuses, structured JSON output (`8192` max tokens, omitting deprecated `temperature` for Gemini `3.x`/`4.x` and OpenRouter ZDR), per-field clamping/dropping (no whole-form rejection), Gemini → OpenRouter failover on unreadable JSON, and explicit reading order with `checkbox` and `signature` blanks.
- **Stage 5–7 ("Blanks to fill" Dialog, Guided Review & Offline Honesty):** Full-screen `BlanksToFillDialog` built from `FormAnalysisResponse.validatedFields()` with **"Read all aloud"** / **Stop**, low-confidence *"Check with counter staff"* markers, tap-to-open exact box, sticky **"All blanks (N)"** reopen button, multi-page draft resume at exact box/page via `FormDraftCodec`, localized Hindi/Telugu/English RAM-only isolation for Aadhaar/PAN/Account numbers, and strict `FormAnalysisSource` provenance so general offline checklists never draw mismatched boxes over scanned paper.

## Implemented Stages (1–10)
- **Stage 1–2:** Core models, `SensitiveFieldPolicy`, `IndianAmountFormatter`, Light (`#FAF9F5`) / Night (`#262624`) theme, SQLCipher encrypted Room + Keystore, DPDP granular setup, exact 4-layout Home/Bank/Car/Police navigation, Pre-Visit Checklists, Safe Local Profile.
- **Stage 3 (Updated Stage 1):** Slide-up scan panel, ML Kit Document Scanner + low-RAM CameraX fallback, multi-page capture, zoom, on-device Aadhaar/PAN hard-blocking, confirmation warning (*"Is this paper blank?"* → **"Yes, it is blank"** / **"Scan again"**) for ink/blue-printed forms with on-device `MASKED` number redaction kept on every upload, and field-only filtering for OTP/PIN/CVV/password inputs (allowing postal `PIN Code`).
- **Stage 4:** FastAPI `/v1/forms/analyze`, `/v1/complaints/organize`, `/v1/official-sources`, Gemini -> OpenRouter `z-ai/glm-5.3-flash` fallback, prompt-injection delimiters, and 30-form evaluation harness (`docs/FORM_READING_EVAL_REPORT.md`).
- **Stage 5–6:** Android `SpeechRecognizer` + `TextToSpeech` voice loop with slow letter-by-letter spelling, giant keypad fallback, highlighted numbered box overlay (`GuidedBoxCanvas`), giant copy-onto-paper mode, Save & Resume, and Final Review / Signature / Documents / Counter screen.
- **Stage 7–8:** Cash denomination counter, Loan `"Say Amount"` + Indian words + purpose + no-approval warning, Transfer digit-by-digit Account/IFSC check, Learner License 15-question road-sign Mock Test, DL Renewal expiry + Age 40+ Form 1A checker, Ownership Transfer Buyer/Seller guide, Lost Item Report, and verbatim Written Complaint PDF generator.
- **Stage 9–10:** Unified error recovery (`NO_INTERNET`, `BAD_PHOTO`, `UNHEARD_SPEECH`, `MODEL_FAILURE`, `PERMISSION_DENIED`) with spoken next steps, ProGuard/R8 release rules, signed AAB config, Privacy Policy, Play Data Safety, and Play Store publishing steps.
