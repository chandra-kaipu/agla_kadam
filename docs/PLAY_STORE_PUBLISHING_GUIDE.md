# Signed AAB & Google Play Store Publishing Guide (`aglakadam`)

## 1. Pre-Upload Target SDK Check (Mandatory for Play Store)
Since August 31, 2026, Google Play requires new apps to target **Android 16 (API 36)**.
On this development machine, `platforms;android-35` and `platforms;android-37.0` are installed. Before uploading to Play Console:
1. Open **Android Studio → Settings → Languages & Frameworks → Android SDK**.
2. Install **Android 16.0 (API Level 36)** SDK Platform.
3. Update `compileSdk = 36` and `targetSdk = 36` in `android/app/build.gradle.kts` (alongside AGP 8.9+ if needed) and re-run `testDebugUnitTest` + `bundleRelease`.

## 2. Generate Your Upload Keystore (Run Once, Keep Safe!)
```powershell
& "C:\Users\kaipu\.jdks\jbr-21.0.11\bin\keytool.exe" -genkeypair -v `
  -keystore "C:\Users\kaipu\aglakadam-upload-keystore.jks" `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias aglakadam-upload
```
Keep the `.jks` file and passwords outside the project repository (never commit to Git!).

## 3. Configure `keystore.properties` and Production Backend URL
1. Copy `android/keystore.properties.example` to `android/keystore.properties` and enter your `.jks` path and passwords.
2. Supply your real production HTTPS FastAPI domain via `-Paglakadam.releaseBackendUrl=https://api.yourdomain.in/` (or set `aglakadam.releaseBackendUrl` in `android/local.properties`). Release builds intentionally fail if the URL still points to the placeholder `https://api.aglakadam.example.org/` or uses non-HTTPS. On the backend server `.env`, enable `GEMINI_PAID_TIER_CONFIRMED=true` (when Cloud Billing is enabled) and/or `OPENROUTER_API_KEY` with `OPENROUTER_ENFORCE_ZDR=true`.

## 4. Build the Signed Release AAB
```powershell
$env:JAVA_HOME = "C:\Users\kaipu\.jdks\jbr-21.0.11"
Set-Location "c:\Users\kaipu\OneDrive\Desktop\aglakadam\android"
& "C:\Users\kaipu\.gradle\wrapper\dists\gradle-8.10.2-bin\a04bxjujx95o3nb99gddekhwo\gradle-8.10.2\bin\gradle.bat" `
  bundleRelease -Paglakadam.releaseBackendUrl=https://api.yourdomain.in/ --offline --no-daemon
```
Signed AAB output path:
`%LOCALAPPDATA%\AglaKadamBuild\app\outputs\bundle\release\app-release.aab`

## 5. Google Play Console Submission Steps
1. **Create App:** Set name **FormSaathi (AglaKadam)**, Free app, Default language **English (India)**, plus **Telugu** and **Hindi** store listings.
2. **Store Listing Assets:**
   - App icon (`512x512` PNG), Feature Graphic (`1024x500` PNG), and at least 4 phone screenshots (Home, Bank, Car, Police, Guided Box View).
   - Include disclaimer explicitly at top of description: *"FormSaathi is an independent accessibility guide for filling physical paper forms. It is NOT an official government, police, RTO, or bank app and does not process loans or file police FIRs online."*
3. **App Content Declarations:**
   - Upload hosted `PRIVACY_POLICY.md` URL.
   - Fill **Data safety** using `docs/PLAY_STORE_DATA_SAFETY.md`.
   - Complete **Government Apps** & **Financial Features** declarations (clearly non-affiliated, non-lending).
   - Target audience: **18+** (older adults / seniors).
4. **Closed Testing Track First:** Upload `app-release.aab` to **Internal / Closed Testing** and verify on 5–10 real elderly user devices (including a low-RAM Android 8/9/10 phone) before promoting to Production.
