# Local Backend Setup & USB Phone Testing (`aglakadam`)

This guide explains how to connect the **FormSaathi (`aglakadam`)** Android app on your phone (such as **Samsung M06**) to the FastAPI backend on your PC without putting any API keys inside the APK or Git.

---

## 1. Configure API Keys in `backend/.env`

1. Copy the template:
   ```powershell
   Copy-Item "backend\.env.example" "backend\.env"
   ```
2. Edit `backend\.env` (`backend/.env` is ignored by Git — **never commit it**):

   ```env
   # Primary Form Vision (Google AI Studio)
   GEMINI_API_KEY=your_google_ai_studio_key
   GEMINI_VISION_MODEL=gemini-3.8-flash
   GEMINI_LIVE_AUDIO_MODEL=gemini-4-live
   # ONLY set true if paid billing is genuinely enabled on your Google Cloud project!
   GEMINI_PAID_TIER_CONFIRMED=false

   # Backup Vision & Reasoning (OpenRouter with strict Zero Data Retention)
   OPENROUTER_API_KEY=your_openrouter_key
   OPENROUTER_BASE_URL=https://openrouter.ai/api/v1
   OPENROUTER_BACKUP_MODEL=z-ai/glm-5.3-flash
   OPENROUTER_ENFORCE_ZDR=true

   # Safety & Cost Guardrails
   ALLOW_FREE_TIER_DUMMY_ONLY=true
   RATE_LIMIT_PER_MINUTE=20
   DAILY_COST_LIMIT_USD=5.0
   MAX_IMAGE_BYTES=8388608
   ```

### Privacy & Billing Rules
- **Built-in Practice Slip (`is_dummy_form = true`):** Works even on Google AI Studio free tier (`GEMINI_PAID_TIER_CONFIRMED=false`) when `ALLOW_FREE_TIER_DUMMY_ONLY=true`, so you can verify scanning and field extraction safely on synthetic forms.
- **Real User Paper Forms (`is_dummy_form = false`):** Blocked (`HTTP 403`) unless **either**:
  - `GEMINI_PAID_TIER_CONFIRMED=true` (when Cloud Billing is enabled so inputs are excluded from training/human review), **or**
  - `OPENROUTER_API_KEY` is set with `OPENROUTER_ENFORCE_ZDR=true` (routing strictly via `provider: {"zdr": true, "allow_fallbacks": false}`; confirmed live via `https://openrouter.ai/api/v1/endpoints/zdr` with **44** strict zero-retention endpoints for `z-ai/glm-5.3-flash`).

---

## 2. Start the FastAPI Server

From `aglakadam/backend`:
```powershell
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```
Or run `backend\run_backend.ps1`. Confirm it is healthy:
```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
```

---

## 3. Configure Backend URL in Gradle

- **Debug builds** read `aglakadam.debugBackendUrl` from `android/local.properties` (defaults to `http://127.0.0.1:8000/` when unset):
  ```properties
  sdk.dir=C\:\\Users\\kaipu\\AppData\\Local\\Android\\Sdk
  aglakadam.debugBackendUrl=http://127.0.0.1:8000/
  ```
  *(On an Android Emulator without `adb reverse`, you can set `aglakadam.debugBackendUrl=http://10.0.2.2:8000/`.)*
- **Release builds** require an explicit HTTPS URL via Gradle property:
  ```powershell
  gradle.bat bundleRelease -Paglakadam.releaseBackendUrl=https://api.yourdomain.in/
  ```
  Release builds intentionally **fail** if `aglakadam.releaseBackendUrl` is still the placeholder (`https://api.aglakadam.example.org/`).

---

## 4. Connect Your Phone Over USB (`adb reverse`)

1. Enable **USB debugging** on your phone, connect via USB (**Transferring files** mode), and install the debug APK:
   ```powershell
   adb install --no-streaming -r "%LOCALAPPDATA%\AglaKadamBuild\app\outputs\apk\debug\app-debug.apk"
   ```
2. Forward phone port `8000` to your PC's FastAPI port `8000`:
   ```powershell
   adb reverse tcp:8000 tcp:8000
   adb reverse --list
   ```

---

## 5. Verify in **Privacy & Theme → Test Backend Connection**

1. Open **FormSaathi** on your phone and tap the **Privacy & Theme** gear icon in the top bar.
2. Ensure **Cloud AI** permission is enabled.
3. Tap **Test Backend Connection (`/v1/config`)**:
   - Expect: `Connected: primary=gemini-3.8-flash, live=gemini-4-live, backup=z-ai/glm-5.3-flash, ZDR=True, realDataAllowed=...`.
4. Go to **Bank → Deposit Money → Scan Blank Form → Practice with Sample Blank Form**:
   - Because this is the built-in practice slip, the app sends `is_dummy_form = true` and progresses from `"Reading your form..."` straight into the detected form fields cleanly. Real camera/ML Kit scans always send `is_dummy_form = false`.
