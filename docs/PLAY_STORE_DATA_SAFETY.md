# Google Play Store Data Safety Form Answers (`com.aglakadam.app`)

Use these exact responses when completing the **Data safety** questionnaire in Google Play Console:

## 1. Overview
- **Does your app collect or share any of the required user data types?** **Yes** *(strictly ephemeral processing when the user opts in to Cloud AI blank-form reading; zero data stored on developer servers, zero data sold or shared for ads).*
- **Is all of the user data collected by your app encrypted in transit?** **Yes** *(HTTPS/TLS enforced via `android:usesCleartextTraffic="false"` and `network_security_config.xml`).*
- **Do you provide a way for users to request that their data is deleted?** **Yes** *(No login/account exists; in-app **Delete my data** wipes all local SQLCipher DB records, scanned JPEGs, PDFs, preferences, and Keystore keys immediately, plus support email listed on the Privacy Policy).*

## 2. Data Types Checklist

| Category | Data Type | Collected? | Shared? | Purpose | Ephemeral? | Optional? |
|---|---|---|---|---|---|---|
| **Personal info** | Name, Address | **No** *(stored ONLY locally inside SQLCipher on user's device if user fills optional Safe Local Profile; never sent to server unless user enters it in an optional Cloud complaint draft)* | No | App functionality | N/A (local-only unless complaint draft) | Yes |
| **Personal info** | User IDs / Govt IDs (Aadhaar, PAN, Account No.) | **No** *(blocked from persistent storage; masked on-device before any scan upload; RAM-only)* | No | — | — | — |
| **Financial info** | Bank account / PIN / CVV / OTP | **No** *(OTP/PIN/CVV/password strictly blocked; account numbers kept volatile RAM-only)* | No | — | — | — |
| **Photos and videos** | Photos (Blank paper form scans) | **Yes** *(only when user turns on Cloud AI and scans a blank form)* | **Yes** *(transmitted to Google AI Studio Paid Tier / OpenRouter ZDR=true solely to locate empty form boxes; not retained or used for training)* | App functionality | **Yes** *(processed in memory only; never saved on backend)* | **Yes** *(user can decline Cloud AI and use offline guides)* |
| **Audio** | Voice / Speech | **No** *(handled by on-device / OS Android `SpeechRecognizer` when user taps Speak; not collected or stored by FormSaathi servers)* | No | App functionality | Yes | Yes |
| **App activity / Crash logs** | Analytics / Ads | **No** | No | — | — | — |

## 3. Financial & Government Policy Declarations
- **Personal Loans Declaration:** Select **"My app does not offer or facilitate personal loans"** — explain that **Borrow Money** is strictly an offline paper-form educational guide & Rupee-to-words helper that never collects loan applications, issues credit, or promises approval.
- **Government Apps Declaration:** Confirm **"No, this app is not affiliated with a government entity"**, ensure all official `.gov.in` / `.rbi.org.in` source URLs appear in-app and in the store description, and retain the **"Not an official government, police, RTO, or bank app"** notice in screenshots and the top banner.
