# AglaKadam Architecture (Stage 1)

## 1. Core Architectural Pillars
1. **Elderly-First Accessible UI**
   - Light theme: `#FAF9F5` background, `#141413` text, `#D97757` primary accent (large headings / >=2dp borders), `#A8492B` high-contrast readable accent text (>=5.2:1 on `#FAF9F5`), `#E8E6DC` subtle dividers, and `#6E6C64` accessible thin button outlines (>=3:1 edge contrast).
   - Night theme: `#262624` background, `#FAF9F5` text, `#E08A6D` accent, `#4A4945` border (plus `#9C9990` accessible button outline).
   - Follow system theme with manual override; 24sp+ titles, 20sp+ body, 56dp+ touch targets, no color-filled buttons, `₹` currency notation everywhere, and fixed positions for **Back**, **Repeat**, and **Help**.

2. **Privacy & Safety by Architecture**
   - **Never Asked / Blocked:** `OTP`, `PIN`, `CVV`, `MPIN`, `password`, `ATM PIN`, `netbanking password` are blocked by `SensitiveFieldPolicy`.
   - **Volatile RAM-Only Secrets:** `Aadhaar`, `PAN`, and `Bank Account Number` are kept strictly in volatile memory (`SensitiveSessionVault` in RAM) and never persisted to Room, DataStore, logs, or exported PDFs. Public `IFSC` codes may be preserved in encrypted local drafts for user convenience.
   - **Encrypted Local Drafts:** Non-sensitive session progress and non-ID profile basics (Name, Address, State) are stored in Room encrypted via `sqlcipher-android` with a random 256-bit passphrase wrapped by Android Keystore (`AES/GCM/NoPadding`).
   - **Pre-Upload On-Device Protection:** All future document scans pass through on-device ML Kit OCR + regex masking before leaving the device; filled forms and personal ID cards are refused before upload.
   - **Zero Client Secrets:** Neither Google AI Studio nor OpenRouter API keys ever exist in the Android binary. All AI requests traverse our FastAPI backend over HTTPS.

3. **Backend AI & Compliance Design**
   - **Primary AI:** Google AI Studio (`gemini-3.8-flash` / `gemini-4-hydrogen` / `gemini-4-live` configured server-side via environment variables and `/v1/config`).
   - **Backup & Drafting AI:** OpenRouter (`z-ai/glm-5.3-flash`, formerly `ox-alpha`) with `provider.zdr = true` (Zero Data Retention) and `allow_fallbacks = false`.
   - **Free-Tier Protection:** `ALLOW_FREE_TIER_DUMMY_ONLY=true` separates development testing on dummy blank forms from paid privacy-protected production access.
   - **Prompt Injection Defense:** Scanned text and official source snippets are isolated inside untrusted data delimiters and validated strictly against typed Pydantic schemas.

```mermaid
flowchart LR
    User["Elderly User (Touch / Voice)"] --> Compose["Jetpack Compose UI (Light #FAF9F5 / Night #262624)"]
    Compose --> VM["MVVM ViewModels"]
    VM --> Vault["SensitiveSessionVault (RAM Only: Aadhaar, PAN, Account No)"]
    VM --> Room["Encrypted Room DB (SQLCipher + Keystore)"]
    VM --> Prefs["DataStore (Language, Theme, Granular Consents)"]
    VM --> Net["HTTPS Client (OkHttp + Retrofit)"]
    Net --> API["FastAPI Proxy (Rate Limit, Cost Cap, ZDR & Paid-Tier Gate)"]
    API --> Gemini["Google AI Studio (Gemini Flash / Live)"]
    API --> OpenRouter["OpenRouter (z-ai/glm-5.3-flash, ZDR=true)"]
```
