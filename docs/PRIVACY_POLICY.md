# FormSaathi (AglaKadam) Privacy Policy

**Effective Date:** 2026-12-17  
**App Package:** `com.aglakadam.app`

## 1. Plain-Language Summary
FormSaathi is a free helper tool designed to help elderly users read and complete physical Bank, RTO (Car), and Police paper forms in Telugu, Hindi, and English.

- **Not an Official App:** FormSaathi is NOT affiliated with any government agency, RTO, police department, or bank. It does not submit forms, issue loans, or file police reports online.
- **No Login Required:** You do not create an account, email, or password to use FormSaathi.
- **What We Never Ask or Store:** We never ask for **OTP, ATM PIN, CVV, MPIN, or passwords**. We never store **Aadhaar numbers, PAN numbers, or Bank Account numbers** on your phone or on our server.

## 2. Permissions & How Data Is Processed
You choose each permission separately during setup and can turn any permission off anytime in **Privacy & Theme**:

1. **Camera (Optional):** Used only to scan blank paper forms using Google ML Kit Document Scanner or on-device CameraX. Scanned copies stay inside app-private phone storage.
2. **Pre-Upload Privacy Shield (On-Device):** Before any scanned page can leave your phone, on-device ML Kit text recognition checks for personal ID cards (`Aadhaar`, `PAN`) or filled handwriting and blocks upload. Any detected 12-digit Aadhaar, PAN, or 9–18 digit numbers are painted over with black `MASKED` bars on the upload copy on your phone.
3. **Microphone (Optional):** Used only when you tap **Speak** to transcribe your form box answer or complaint words via Android Speech Recognition. Audio is not recorded or stored by FormSaathi.
4. **Cloud AI Reading (Optional):** When you turn on Cloud AI and confirm a masked blank form scan, the masked blank image is sent over **HTTPS** to our backend proxy, which routes only through privacy-protected paid tiers (Google AI Studio Paid Tier — inputs not used for model training — and OpenRouter `z-ai/glm-5.3-flash` with Zero Data Retention `zdr=true`). Our backend does not store scanned form images or user answers.

## 3. Local Storage, Security & Deletion
- Optional non-secret basic details (Name, Guardian Name, DOB, Address, PIN Code, State) and incomplete draft progress are encrypted on your phone using **SQLCipher (256-bit AES)** with a key protected by **Android Keystore (`AES/GCM/NoPadding`)**.
- Android cloud backups and unencrypted device transfers are disabled (`android:allowBackup="false"`).
- **Delete My Data:** Tapping **Delete my data** in **Privacy & Theme** immediately erases all saved basic details, drafts, scanned images, generated PDFs, preferences, and encryption keys from your phone.

## 4. India DPDP Act Compliance & Contact
In accordance with India's Digital Personal Data Protection Act, 2023 and DPDP Rules, 2025:
- Consent is granular, plain-language, and withdrawable at any time without locking offline helpers.
- Grievance / Privacy Contact: `[INSERT_DEVELOPER_SUPPORT_EMAIL]`
