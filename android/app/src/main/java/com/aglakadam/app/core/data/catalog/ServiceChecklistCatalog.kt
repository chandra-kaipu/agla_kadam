package com.aglakadam.app.core.data.catalog

import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination

data class ServiceGuidance(
    val destination: ServiceDestination,
    val title: String,
    val summary: String,
    val documentsToCarry: List<String>,
    val keyRulesAndWarnings: List<String>,
    val officialSourceLabel: String,
    val officialSourceUrl: String,
    val lastCheckedDate: String,
    val upcomingStageNote: String
)

object ServiceChecklistCatalog {

    const val LAST_VERIFIED_DATE = "2026-12-10"

    fun getGuidance(
        destination: ServiceDestination,
        language: AppLanguage,
        selectedState: String = ""
    ): ServiceGuidance {
        val stateSuffix = if (selectedState.isNotBlank()) " ($selectedState)" else ""
        return when (language) {
            AppLanguage.ENGLISH -> englishGuidance(destination, stateSuffix)
            AppLanguage.HINDI -> hindiGuidance(destination, stateSuffix)
            AppLanguage.TELUGU -> teluguGuidance(destination, stateSuffix)
        }
    }

    private fun englishGuidance(dest: ServiceDestination, stateSuffix: String): ServiceGuidance = when (dest) {
        ServiceDestination.BANK_DEPOSIT -> ServiceGuidance(
            destination = dest,
            title = "Deposit Money",
            summary = "Prepare cash or cheque deposit slip clearly before standing at the bank counter.",
            documentsToCarry = listOf(
                "Bank Passbook (to verify account number and branch)",
                "Original Aadhaar or PAN (required by RBI rules for cash deposits of ₹50,000 or more)",
                "Blue or black ballpoint pen (avoid gel pens on cheques)",
                "Cash notes sorted by denomination (₹500, ₹200, ₹100) or crossed Cheque"
            ),
            keyRulesAndWarnings = listOf(
                "Keep the counterfoil stamped by the cashier as proof.",
                "Never share your ATM PIN or OTP with anyone in the bank queue."
            ),
            officialSourceLabel = "RBI Customer Guidelines",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Guided blank-slip camera scan & denomination helper opens in Stages 3–7."
        )

        ServiceDestination.BANK_BORROW -> ServiceGuidance(
            destination = dest,
            title = "Borrow Money (Loan Form)",
            summary = "Practice writing your loan amount in digits and Indian words, select your loan purpose, and check documents.",
            documentsToCarry = listOf(
                "Bank Passbook and last 6 months statement / pension slip",
                "Identity & Address proof (Aadhaar / Voter ID / Passport)",
                "PAN Card & 2 recent passport-size photographs",
                "Collateral or Pension PPO / Gold ornaments (if applying for Gold or Pension loan)"
            ),
            keyRulesAndWarnings = listOf(
                "FormSaathi never approves loans and cannot promise approval — only your bank decides.",
                "Always confirm exact interest rate and processing fee with the bank officer before signing."
            ),
            officialSourceLabel = "RBI Fair Practices Code",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Full scanned loan-form box guidance arrives in Stages 3–7; use the Rupee-to-Words converter below right now."
        )

        ServiceDestination.BANK_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "Bank Transfer (NEFT / RTGS / IMPS / DD)",
            summary = "Double-check beneficiary Account Number and 11-character IFSC code character by character before writing.",
            documentsToCarry = listOf(
                "Your Bank Passbook & signed Cheque leaf (if transferring via cheque + slip)",
                "Beneficiary full name, Account Number, and 11-character IFSC code",
                "Blue or black ballpoint pen"
            ),
            keyRulesAndWarnings = listOf(
                "Confirm whether you need NEFT, RTGS (₹2 lakh+), IMPS, or Demand Draft at the counter.",
                "Account number is never saved on this phone for your safety."
            ),
            officialSourceLabel = "RBI NEFT / RTGS Guidelines",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Character-by-character voice verification & IFSC format check completes in Stages 5–7."
        )

        ServiceDestination.BANK_CAMERA -> ServiceGuidance(
            destination = dest,
            title = "Scan Any Other Bank Form",
            summary = "Use the camera scanner to read any blank bank withdrawal, KYC update, FD, or nomination slip.",
            documentsToCarry = listOf(
                "Clean blank paper form from the bank counter",
                "Bank Passbook & original ID card for reference (never scan your Aadhaar/PAN card directly)"
            ),
            keyRulesAndWarnings = listOf(
                "Scan only BLANK forms. Filled forms or ID cards are blocked on-device before upload.",
                "If a box looks unclear, ask bank staff rather than guessing."
            ),
            officialSourceLabel = "RBI KYC & Banking Forms",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "ML Kit Document Scanner + CameraX fallback launches in Stage 3."
        )

        ServiceDestination.CAR_LEARNER_LICENSE -> ServiceGuidance(
            destination = dest,
            title = "Learner License$stateSuffix",
            summary = "Step-by-step Form 2 guidance and official Parivahan road-sign mock test.",
            documentsToCarry = listOf(
                "Age & Address Proof (Aadhaar / Passport / Birth Certificate)",
                "Form 1 (Self-declaration of physical fitness)",
                "Form 1A Medical Certificate signed by a registered doctor (MANDATORY if age 40 or above)",
                "Passport-size photographs (if applying offline at RTO)"
            ),
            keyRulesAndWarnings = listOf(
                "Applicant aged 40+ MUST submit Form 1A medical fitness certificate under Central Motor Vehicles Rules.",
                "Fees vary by state — check Parivahan portal or your RTO counter."
            ),
            officialSourceLabel = "Sarathi Parivahan (MoRTH)",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Official road-sign mock test and Form 2 guided filling arrive in Stage 8."
        )

        ServiceDestination.CAR_DL_RENEWAL -> ServiceGuidance(
            destination = dest,
            title = "Driving License Renewal$stateSuffix",
            summary = "Check expiry rules, Form 1A medical requirement for age 40+, and renewal checklist.",
            documentsToCarry = listOf(
                "Original expired / expiring Driving License",
                "Form 2 (DL Renewal Application)",
                "Form 1A Medical Certificate signed by a registered doctor (MANDATORY at age 40+)",
                "Aadhaar / Address Proof & passport photographs"
            ),
            keyRulesAndWarnings = listOf(
                "Check your DL expiry date: renewals within 1 year of expiry usually avoid re-testing; over 5 years requires fresh test.",
                "Verify exact state renewal fee on Sarathi Parivahan or at your RTO counter."
            ),
            officialSourceLabel = "Sarathi Parivahan DL Services",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Interactive expiry calculator and Form 2/1A box scanner arrive in Stage 8."
        )

        ServiceDestination.CAR_OWNERSHIP_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "Vehicle Ownership Transfer$stateSuffix",
            summary = "Separate guidance for Seller and Buyer (Form 29, Form 30, NOC, and loan release).",
            documentsToCarry = listOf(
                "Original Registration Certificate (RC) & Valid Insurance",
                "Valid Pollution Under Control (PUC) Certificate",
                "Form 29 (2 copies signed by Seller) & Form 30 (signed by both Seller and Buyer)",
                "Form 28 NOC (only if transferring to another state) & Form 35 + Bank NOC (if vehicle had a loan)",
                "Chassis & Engine pencil print + Aadhaar/PAN of Buyer & Seller"
            ),
            keyRulesAndWarnings = listOf(
                "Confirm clearly whether you are the Seller or Buyer before filling Form 29/30.",
                "Seller must report sale within 14 days (same state) or 45 days (inter-state)."
            ),
            officialSourceLabel = "Vahan Parivahan (MoRTH)",
            officialSourceUrl = "https://vahan.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Buyer/Seller split walkthrough and form scanner arrive in Stage 8."
        )

        ServiceDestination.POLICE_LOST_ITEM -> ServiceGuidance(
            destination = dest,
            title = "Lost Item Article$stateSuffix",
            summary = "Prepare clear facts for a Lost Article Report and learn how police issue a Lost Property Certificate.",
            documentsToCarry = listOf(
                "Original Aadhaar or Photo ID of the person reporting",
                "Copy/number of lost document, or IMEI number (from phone box/bill) if phone is lost",
                "Exact date, time, and location where the item was last seen"
            ),
            keyRulesAndWarnings = listOf(
                "For non-criminal loss, many states issue a Lost Article Report online or via station GD entry (not an FIR).",
                "If your item was stolen or money was taken via phone/UPI scam, call 112 or 1930 immediately."
            ),
            officialSourceLabel = "Digital Police Citizen Services",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Guided Lost Item report builder & state certificate steps arrive in Stage 8."
        )

        ServiceDestination.POLICE_WRITTEN_COMPLAINT -> ServiceGuidance(
            destination = dest,
            title = "Written Complaint Format$stateSuffix",
            summary = "Organize your own spoken words into a clear letter addressed to the Station House Officer and save as PDF.",
            documentsToCarry = listOf(
                "Your Aadhaar / Photo ID and active mobile number",
                "Any supporting bills, bank SMS screenshots, or witness names (bring copies)",
                "Two printed/written copies (keep one stamped receiving copy for yourself)"
            ),
            keyRulesAndWarnings = listOf(
                "The app writes ONLY what you say — never invents facts. Review every word before printing.",
                "Saving a PDF does NOT submit a complaint to the police; take it to the station or call 112 in emergencies."
            ),
            officialSourceLabel = "Digital Police Portal",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "Voice-to-PDF complaint builder with Telugu/Hindi/English fonts launches in Stage 8."
        )
    }

    private fun hindiGuidance(dest: ServiceDestination, stateSuffix: String): ServiceGuidance = when (dest) {
        ServiceDestination.BANK_DEPOSIT -> ServiceGuidance(
            destination = dest,
            title = "पैसे जमा करें",
            summary = "बैंक काउंटर पर जाने से पहले नकद या चेक जमा पर्ची साफ-साफ तैयार करें।",
            documentsToCarry = listOf(
                "बैंक पासबुक (खाता नंबर और शाखा जांचने के लिए)",
                "आधार या पैन कार्ड (₹50,000 या अधिक नकद जमा के लिए RBI नियम के अनुसार आवश्यक)",
                "नीला या काला बॉल पेन (चेक पर जेल पेन न इस्तेमाल करें)",
                "नोटों की गिनती (₹500, ₹200, ₹100) या चेक"
            ),
            keyRulesAndWarnings = listOf(
                "कैशियर से मोहर लगी रसीद (काउंटरफॉइल) जरूर संभालकर लें।",
                "लाइन में किसी को भी अपना ATM PIN या OTP कभी न बताएं।"
            ),
            officialSourceLabel = "RBI ग्राहक दिशानिर्देश",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "कैमरा से खाली जमा पर्ची स्कैन और बॉक्स गाइड चरण 3–7 में शुरू होगा।"
        )

        ServiceDestination.BANK_BORROW -> ServiceGuidance(
            destination = dest,
            title = "लोन / उधार फॉर्म",
            summary = "लोन की रकम अंकों और अंग्रेजी शब्दों में लिखने का अभ्यास करें, उद्देश्य चुनें और कागज़ जांचें।",
            documentsToCarry = listOf(
                "बैंक पासबुक और पिछले 6 महीने का स्टेटमेंट / पेंशन स्लिप",
                "पहचान और पते का प्रमाण (आधार / वोटर ID / पासपोर्ट)",
                "पैन कार्ड और 2 पासपोर्ट साइज फोटो",
                "गिरवी दस्तावेज़ / गोल्ड / पेंशन PPO (लोन प्रकार के अनुसार)"
            ),
            keyRulesAndWarnings = listOf(
                "FormSaathi लोन मंजूर नहीं करता और मंजूरी का वादा नहीं करता — फैसला केवल बैंक करता है।",
                "हस्ताक्षर से पहले ब्याज दर और प्रोसेसिंग फीस बैंक अधिकारी से जरूर पूछें।"
            ),
            officialSourceLabel = "RBI फेयर प्रैक्टिस कोड",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "खाली लोन फॉर्म स्कैन चरण 3–7 में आएगा; नीचे रुपये से शब्द कनवर्टर अभी इस्तेमाल करें।"
        )

        ServiceDestination.BANK_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "बैंक ट्रांसफर (NEFT / RTGS / IMPS / DD)",
            summary = "लिखने से पहले प्राप्तकर्ता का खाता नंबर और 11 अक्षरों का IFSC कोड अक्षर-दर-अक्षर जांचें।",
            documentsToCarry = listOf(
                "आपकी बैंक पासबुक और हस्ताक्षरित चेक (यदि चेक से भेज रहे हैं)",
                "पाने वाले का पूरा नाम, खाता नंबर और 11 अक्षरों का IFSC कोड",
                "नीला या काला बॉल पेन"
            ),
            keyRulesAndWarnings = listOf(
                "काउंटर पर तय करें कि NEFT, RTGS (₹2 लाख+), IMPS या DD भेजना है।",
                "आपकी सुरक्षा के लिए खाता नंबर इस फोन में कभी सेव नहीं किया जाता।"
            ),
            officialSourceLabel = "RBI NEFT / RTGS नियम",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "अक्षर-दर-अक्षर बोलकर जांच और IFSC सत्यापन चरण 5–7 में जुड़ेगा।"
        )

        ServiceDestination.BANK_CAMERA -> ServiceGuidance(
            destination = dest,
            title = "कैमरा से अन्य बैंक फॉर्म",
            summary = "निकासी, KYC अपडेट, FD या नॉमिनी जैसे किसी भी खाली बैंक फॉर्म को स्कैन करें।",
            documentsToCarry = listOf(
                "बैंक काउंटर से लिया गया साफ खाली फॉर्म",
                "देखकर लिखने के लिए पासबुक और मूल पहचान पत्र (आधार/पैन कार्ड सीधे स्कैन न करें)"
            ),
            keyRulesAndWarnings = listOf(
                "केवल खाली फॉर्म स्कैन करें। भरे हुए फॉर्म या ID कार्ड अपलोड से पहले ही रोक दिए जाते हैं।",
                "कोई बॉक्स धुंधला दिखे तो अनुमान न लगाएं, बैंक कर्मचारी से पूछें।"
            ),
            officialSourceLabel = "RBI KYC व बैंकिंग नियम",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "ML Kit डॉक्यूमेंट स्कैनर और CameraX फॉलबैक चरण 3 में शुरू होगा।"
        )

        ServiceDestination.CAR_LEARNER_LICENSE -> ServiceGuidance(
            destination = dest,
            title = "लर्नर लाइसेंस$stateSuffix",
            summary = "फॉर्म 2 की पूरी जानकारी और आधिकारिक परिवहन ट्रैफिक चिन्ह मॉक टेस्ट।",
            documentsToCarry = listOf(
                "आयु और पते का प्रमाण (आधार / पासपोर्ट / जन्म प्रमाणपत्र)",
                "फॉर्म 1 (शारीरिक फिटनेस की स्व-घोषणा)",
                "फॉर्म 1A मेडिकल प्रमाणपत्र डॉक्टर के हस्ताक्षर सहित (यदि उम्र 40+ है तो अनिवार्य)",
                "पासपोर्ट साइज फोटो (यदि ऑफलाइन RTO में दे रहे हैं)"
            ),
            keyRulesAndWarnings = listOf(
                "मोटर वाहन नियमों के अनुसार 40 वर्ष से अधिक उम्र वालों के लिए फॉर्म 1A अनिवार्य है।",
                "फीस राज्य के अनुसार बदलती है — सारथी पोर्टल या RTO काउंटर पर जांचें।"
            ),
            officialSourceLabel = "सारथी परिवहन (MoRTH)",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "आधिकारिक ट्रैफिक साइन मॉक टेस्ट और फॉर्म 2 स्कैनर चरण 8 में आएगा।"
        )

        ServiceDestination.CAR_DL_RENEWAL -> ServiceGuidance(
            destination = dest,
            title = "लाइसेंस नवीनीकरण$stateSuffix",
            summary = "समाप्ति तिथि नियम, 40+ उम्र के लिए फॉर्म 1A मेडिकल और दस्तावेज़ सूची जांचें।",
            documentsToCarry = listOf(
                "मूल ड्राइविंग लाइसेंस",
                "फॉर्म 2 (DL नवीनीकरण आवेदन)",
                "फॉर्म 1A डॉक्टर द्वारा हस्ताक्षरित मेडिकल प्रमाणपत्र (40+ उम्र में अनिवार्य)",
                "आधार / पते का प्रमाण और फोटो"
            ),
            keyRulesAndWarnings = listOf(
                "यदि समाप्ति के 1 साल के अंदर नवीनीकरण हो तो सामान्यतः दोबारा टेस्ट नहीं होता; 5 साल बाद नया टेस्ट देना होता है।",
                "सही फीस सारथी पोर्टल या RTO काउंटर पर जांचें।"
            ),
            officialSourceLabel = "सारथी परिवहन DL सेवाएं",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "एक्सपायरी जांच और फॉर्म 2/1A स्कैन गाइड चरण 8 में जुड़ेगा।"
        )

        ServiceDestination.CAR_OWNERSHIP_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "गाड़ी नाम ट्रांसफर (RC)$stateSuffix",
            summary = "खरीदार और विक्रेता के लिए अलग-अलग गाइड (फॉर्म 29, फॉर्म 30, NOC और लोन समाप्ति)।",
            documentsToCarry = listOf(
                "मूल RC और वैध बीमा (Insurance)",
                "वैध प्रदूषण प्रमाणपत्र (PUC)",
                "फॉर्म 29 (विक्रेता के हस्ताक्षर सहित 2 प्रतियां) और फॉर्म 30 (दोनों के हस्ताक्षर)",
                "फॉर्म 28 NOC (दूसरे राज्य में बेचने पर) और फॉर्म 35 + बैंक NOC (यदि लोन था)",
                "चेसिस पेंसिल प्रिंट और खरीदार-विक्रेता का आधार/पैन"
            ),
            keyRulesAndWarnings = listOf(
                "फॉर्म भरने से पहले साफ चुनें कि आप विक्रेता हैं या खरीदार।",
                "विक्रेता को बिक्री के 14 दिन (उसी राज्य) या 45 दिन (दूसरे राज्य) के भीतर सूचना देनी चाहिए।"
            ),
            officialSourceLabel = "वाहन परिवहन (MoRTH)",
            officialSourceUrl = "https://vahan.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "खरीदार/विक्रेता चरणबद्ध गाइड चरण 8 में उपलब्ध होगा।"
        )

        ServiceDestination.POLICE_LOST_ITEM -> ServiceGuidance(
            destination = dest,
            title = "खोया सामान रिपोर्ट$stateSuffix",
            summary = "खोई वस्तु के विवरण तैयार करें और जानें कि पुलिस खोया प्रमाणपत्र कैसे जारी करती है।",
            documentsToCarry = listOf(
                "शिकायतकर्ता का मूल आधार या फोटो पहचान पत्र",
                "खोए दस्तावेज़ की फोटो/नंबर या खोए फोन का IMEI नंबर (बिल/बॉक्स से)",
                "सामान आखिरी बार किस तारीख, समय और जगह दिखा"
            ),
            keyRulesAndWarnings = listOf(
                "सामान्य सामान खोने पर कई राज्यों में ऑनलाइन Lost Article Report या थाने की GD एंट्री होती है (FIR नहीं)।",
                "यदि चोरी हुई है या फोन/UPI से पैसे कटे हैं तो तुरंत 112 या 1930 पर कॉल करें।"
            ),
            officialSourceLabel = "डिजिटल पुलिस नागरिक सेवाएं",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "खोया सामान रिपोर्ट बिल्डर और राज्य पोर्टल गाइड चरण 8 में आएगा।"
        )

        ServiceDestination.POLICE_WRITTEN_COMPLAINT -> ServiceGuidance(
            destination = dest,
            title = "लिखित शिकायत प्रारूप$stateSuffix",
            summary = "आपकी अपनी बोली हुई बातों से थाना प्रभारी के नाम साफ आवेदन तैयार करें और PDF सेव करें।",
            documentsToCarry = listOf(
                "आपका आधार / पहचान पत्र और चालू मोबाइल नंबर",
                "सबूत की प्रतियां (रसीद, बैंक SMS या गवाह का नाम)",
                "आवेदन की दो प्रतियां (एक पर थाने की रिसीविंग मोहर जरूर लें)"
            ),
            keyRulesAndWarnings = listOf(
                "ऐप सिर्फ वही लिखता है जो आपने बोला है — कोई नई बात नहीं जोड़ता। प्रिंट से पहले पूरा पढ़ें।",
                "PDF सेव करने से शिकायत दर्ज नहीं होती; इसे थाने में जमा करें या आपातकाल में 112 पर कॉल करें।"
            ),
            officialSourceLabel = "डिजिटल पुलिस पोर्टल",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "आवाज़ से हिन्दी/तेलुगु/अंग्रेज़ी PDF शिकायत ड्राफ्टर चरण 8 में शुरू होगा।"
        )
    }

    private fun teluguGuidance(dest: ServiceDestination, stateSuffix: String): ServiceGuidance = when (dest) {
        ServiceDestination.BANK_DEPOSIT -> ServiceGuidance(
            destination = dest,
            title = "డబ్బు జమ ఫారం",
            summary = "బ్యాంక్ కౌంటర్ వద్దకు వెళ్ళే ముందు నగదు లేదా చెక్ డిపాజిట్ స్లిప్‌ను స్పష్టంగా సిద్ధం చేయండి.",
            documentsToCarry = listOf(
                "బ్యాంక్ పాస్‌బుక్ (ఖాతా నంబర్ మరియు బ్రాంచ్ సరిచూసుకోవడానికి)",
                "ఆధార్ లేదా పాన్ కార్డు (₹50,000 లేదా అంతకంటే ఎక్కువ నగదు జమకు RBI నిబంధన ప్రకారం అవసరం)",
                "నీలం లేదా నలుపు బాల్ పెన్ (చెక్‌లపై జెల్ పెన్ వాడవద్దు)",
                "నోట్ల లెక్క (₹500, ₹200, ₹100) లేదా క్రాస్ చేసిన చెక్"
            ),
            keyRulesAndWarnings = listOf(
                "క్యాషియర్ స్టాంప్ వేసిన కౌంటర్‌ఫాయిల్ రసీదును తప్పకుండా భద్రపరచుకోండి.",
                "బ్యాంక్ లైన్‌లో ఎవరికీ మీ ATM PIN లేదా OTP చెప్పవద్దు."
            ),
            officialSourceLabel = "RBI కస్టమర్ మార్గదర్శకాలు",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "ఖాళీ ఫారం కెమెరా స్కాన్ మరియు గడిల మార్గదర్శకం దశలు 3–7లో వస్తాయి."
        )

        ServiceDestination.BANK_BORROW -> ServiceGuidance(
            destination = dest,
            title = "రుణ ఫారం (లోన్)",
            summary = "రుణం మొత్తాన్ని అంకెలు మరియు ఆంగ్ల పదాలలో రాయడం సాధన చేయండి, కారణం ఎంచుకోండి, పత్రాలు చూడండి.",
            documentsToCarry = listOf(
                "బ్యాంక్ పాస్‌బుక్ మరియు గత 6 నెలల స్టేట్‌మెంట్ / పెన్షన్ స్లిప్",
                "గుర్తింపు & చిరునామా పత్రం (ఆధార్ / ఓటర్ ID / పాస్‌పోర్ట్)",
                "పాన్ కార్డు మరియు 2 పాస్‌పోర్ట్ సైజు ఫోటోలు",
                "లోన్ రకాన్ని బట్టి బంగారం / పెన్షన్ PPO / ఆస్తి పత్రాలు"
            ),
            keyRulesAndWarnings = listOf(
                "FormSaathi లోన్ మంజూరు చేయదు మరియు హామీ ఇవ్వదు — బ్యాంక్ మాత్రమే నిర్ణయం తీసుకుంటుంది.",
                "సంతకం చేసే ముందు వడ్డీ రేటు మరియు ప్రాసెసింగ్ ఫీజును బ్యాంక్ అధికారిని అడిగి తెలుసుకోండి."
            ),
            officialSourceLabel = "RBI ఫెయిర్ ప్రాక్టీసెస్ కోడ్",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "లోన్ ఫారం స్కానర్ దశలు 3–7లో వస్తుంది; క్రింద రూపాయల నుండి పదాల కన్వర్టర్‌ను ఇప్పుడే వాడండి."
        )

        ServiceDestination.BANK_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "బ్యాంక్ ట్రాన్స్‌ఫర్ (NEFT / RTGS / IMPS / DD)",
            summary = "రాయడానికి ముందు అందుకునేవారి ఖాతా నంబర్ మరియు 11 అక్షరాల IFSC కోడ్‌ను ఒక్కో అక్షరం సరిచూసుకోండి.",
            documentsToCarry = listOf(
                "మీ బ్యాంక్ పాస్‌బుక్ మరియు సంతకం చేసిన చెక్",
                "డబ్బు పొందేవారి పూర్తి పేరు, ఖాతా నంబర్, 11 అక్షరాల IFSC కోడ్",
                "నీలం లేదా నలుపు బాల్ పెన్"
            ),
            keyRulesAndWarnings = listOf(
                "కౌంటర్ వద్ద NEFT, RTGS (₹2 లక్షలు+), IMPS లేదా DD ఏది అవసరమో నిర్ధారించుకోండి.",
                "మీ భద్రత కోసం ఖాతా నంబర్ ఈ ఫోన్‌లో ఎప్పుడూ సేవ్ చేయబడదు."
            ),
            officialSourceLabel = "RBI NEFT / RTGS మార్గదర్శకాలు",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "ఒక్కో అక్షరం విని నిర్ధారించుకునే సదుపాయం దశలు 5–7లో చేరుతుంది."
        )

        ServiceDestination.BANK_CAMERA -> ServiceGuidance(
            destination = dest,
            title = "ఇతర బ్యాంక్ ఫారం స్కాన్",
            summary = "విత్‌డ్రాయల్, KYC అప్‌డేట్, FD లేదా నామినీ వంటి ఏ ఖాళీ బ్యాంక్ ఫారాన్నైనా కెమెరాతో స్కాన్ చేయండి.",
            documentsToCarry = listOf(
                "బ్యాంక్ కౌంటర్ నుండి తీసుకున్న ఖాళీ ఫారం",
                "చూసి రాయడానికి పాస్‌బుక్ మరియు ఒరిజినల్ ID కార్డు (ఆధార్/పాన్ కార్డును నేరుగా స్కాన్ చేయవద్దు)"
            ),
            keyRulesAndWarnings = listOf(
                "కేవలం ఖాళీ ఫారాలను మాత్రమే స్కాన్ చేయండి. నింపిన ఫారాలు లేదా ID కార్డులు అప్‌లోడ్ కాకుండానే ఆపబడతాయి.",
                "ఏదైనా గడి స్పష్టంగా లేకపోతే ఊహించి రాయకుండా బ్యాంక్ సిబ్బందిని అడగండి."
            ),
            officialSourceLabel = "RBI KYC & బ్యాంకింగ్ నియమాలు",
            officialSourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "ML Kit స్కానర్ మరియు CameraX ఫాల్‌బ్యాక్ దశ 3లో వస్తాయి."
        )

        ServiceDestination.CAR_LEARNER_LICENSE -> ServiceGuidance(
            destination = dest,
            title = "లెర్నర్ లైసెన్స్$stateSuffix",
            summary = "ఫారం 2 దరఖాస్తు సహాయం మరియు అధికారిక పరివాహన్ ట్రాఫిక్ గుర్తుల మాక్ టెస్ట్.",
            documentsToCarry = listOf(
                "వయస్సు & చిరునామా రుజువు (ఆధార్ / పాస్‌పోర్ట్ / జనన ధృవీకరణ పత్రం)",
                "ఫారం 1 (శారీరక దృఢత్వ స్వీయ ప్రకటన)",
                "ఫారం 1A డాక్టర్ సంతకం చేసిన మెడికల్ సర్టిఫికేట్ (40+ ఏళ్లు దాటిన వారికి తప్పనిసరి)",
                "పాస్‌పోర్ట్ సైజు ఫోటోలు (RTO ఆఫీసులో ఆఫ్‌లైన్ దరఖాస్తుకు)"
            ),
            keyRulesAndWarnings = listOf(
                "మోటార్ వాహన నిబంధనల ప్రకారం 40 ఏళ్లు నిండిన వారికి ఫారం 1A మెడికల్ సర్టిఫికేట్ తప్పనిసరి.",
                "ఫీజులు రాష్ట్రాన్ని బట్టి మారుతాయి — సారథి పోర్టల్ లేదా RTO కౌంటర్‌లో చూసుకోండి."
            ),
            officialSourceLabel = "సారథి పరివాహన్ (MoRTH)",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "అధికారిక ట్రాఫిక్ సైన్ మాక్ టెస్ట్ మరియు ఫారం 2 గైడ్ దశ 8లో వస్తాయి."
        )

        ServiceDestination.CAR_DL_RENEWAL -> ServiceGuidance(
            destination = dest,
            title = "లైసెన్స్ రెన్యువల్$stateSuffix",
            summary = "గడువు నియమాలు, 40+ ఏళ్ల వారికి ఫారం 1A వైద్య నిబంధన మరియు అవసరమైన పత్రాలు చూడండి.",
            documentsToCarry = listOf(
                "అసలు డ్రైవింగ్ లైసెన్స్",
                "ఫారం 2 (DL రెన్యువల్ దరఖాస్తు)",
                "ఫారం 1A రిజిస్టర్డ్ డాక్టర్ మెడికల్ సర్టిఫికేట్ (40+ వయస్సు వారికి తప్పనిసరి)",
                "ఆధార్ / చిరునామా రుజువు మరియు ఫోటోలు"
            ),
            keyRulesAndWarnings = listOf(
                "గడువు ముగిసిన 1 సంవత్సరంలోపు రెన్యువల్ చేస్తే సాధారణంగా మళ్ళీ టెస్ట్ ఉండదు; 5 ఏళ్లు దాటితే కొత్త టెస్ట్ అవసరం.",
                "సరైన ఫీజును సారథి పోర్టల్ లేదా RTO కౌంటర్‌లో నిర్ధారించుకోండి."
            ),
            officialSourceLabel = "సారథి పరివాహన్ DL సేవలు",
            officialSourceUrl = "https://sarathi.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "గడువు కాలిక్యులేటర్ మరియు ఫారం 2/1A గైడ్ దశ 8లో వస్తాయి."
        )

        ServiceDestination.CAR_OWNERSHIP_TRANSFER -> ServiceGuidance(
            destination = dest,
            title = "వాహన ఓనర్‌షిప్ ట్రాన్స్‌ఫర్$stateSuffix",
            summary = "అమ్మకందారు మరియు కొనుగోలుదారులకు వేర్వేరు మార్గదర్శకం (ఫారం 29, ఫారం 30, NOC, లోన్ క్లియరెన్స్).",
            documentsToCarry = listOf(
                "అసలు RC మరియు చెల్లుబాటు అయ్యే ఇన్సూరెన్స్",
                "చెల్లుబాటు అయ్యే PUC సర్టిఫికేట్",
                "ఫారం 29 (అమ్మకందారు సంతకంతో 2 కాపీలు) & ఫారం 30 (ఇద్దరి సంతకాలు)",
                "ఫారం 28 NOC (వేరే రాష్ట్రానికి బదిలీ అయితే) & ఫారం 35 + బ్యాంక్ NOC (లోన్ ఉంటే)",
                "ఛాసిస్ పెన్సిల్ ప్రింట్ & ఇద్దరి ఆధార్/పాన్"
            ),
            keyRulesAndWarnings = listOf(
                "ఫారం నింపే ముందు మీరు కొనుగోలుదారుడా లేదా అమ్మకందారుడా అనేది ఎంచుకోండి.",
                "అమ్మకందారు 14 రోజుల్లో (అదే రాష్ట్రం) లేదా 45 రోజుల్లో (వేరే రాష్ట్రం) RTO కు తెలియజేయాలి."
            ),
            officialSourceLabel = "వాహన్ పరివాహన్ (MoRTH)",
            officialSourceUrl = "https://vahan.parivahan.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "కొనుగోలుదారు/అమ్మకందారు పూర్తి గైడ్ దశ 8లో అందుబాటులోకి వస్తుంది."
        )

        ServiceDestination.POLICE_LOST_ITEM -> ServiceGuidance(
            destination = dest,
            title = "పోయిన వస్తువు నివేదిక$stateSuffix",
            summary = "పోయిన వస్తువు వివరాలను సిద్ధం చేసి, పోలీసులు సర్టిఫికేట్ ఎలా జారీ చేస్తారో తెలుసుకోండి.",
            documentsToCarry = listOf(
                "ఫిర్యాదుదారు అసలు ఆధార్ లేదా ఫోటో ID",
                "పోయిన పత్రం నంబర్ లేదా పోయిన ఫోన్ IMEI నంబర్ (బాక్స్/బిల్ నుండి)",
                "వస్తువు చివరిసారిగా ఎక్కడ, ఎప్పుడు కనిపించిందో ఆ వివరాలు"
            ),
            keyRulesAndWarnings = listOf(
                "నేరం కాని సాధారణ నష్టానికి అనేక రాష్ట్రాల్లో ఆన్‌లైన్ Lost Article Report లేదా స్టేషన్ GD ఎంట్రీ ఇస్తారు (FIR కాదు).",
                "దొంగతనం జరిగితే లేదా ఫోన్/UPI మోసంలో డబ్బు పోతే వెంటనే 112 లేదా 1930 కు కాల్ చేయండి."
            ),
            officialSourceLabel = "డిజిటల్ పోలీస్ పౌర సేవలు",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "పోయిన వస్తువు రిపోర్ట్ బిల్డర్ దశ 8లో వస్తుంది."
        )

        ServiceDestination.POLICE_WRITTEN_COMPLAINT -> ServiceGuidance(
            destination = dest,
            title = "వ్రాతపూర్వక ఫిర్యాదు ఫార్మాట్$stateSuffix",
            summary = "మీరు చెప్పిన మాటలతోనే స్టేషన్ ఆఫీసర్‌కు లేఖ తయారు చేసి PDF గా సేవ్ చేసుకోండి.",
            documentsToCarry = listOf(
                "మీ ఆధార్ / ఫోటో ID మరియు పనిచేసే మొబైల్ నంబర్",
                "ఆధారాల కాపీలు (బిల్లులు, బ్యాంక్ SMS స్క్రీన్‌షాట్లు లేదా సాక్షి పేరు)",
                "దరఖాస్తు రెండు కాపీలు (ఒకదానిపై పోలీసు రిసీవింగ్ స్టాంప్ తీసుకోండి)"
            ),
            keyRulesAndWarnings = listOf(
                "ఈ యాప్ మీరు చెప్పిన మాటలను మాత్రమే రాస్తుంది — కొత్త విషయాలు కల్పించదు. ప్రింట్ ముందు ప్రతి లైన్ చదవండి.",
                "PDF సేవ్ చేయడం వల్ల పోలీసులకు ఫిర్యాదు అందదు; స్టేషన్‌లో ఇవ్వండి లేదా అత్యవసరమైతే 112 కు కాల్ చేయండి."
            ),
            officialSourceLabel = "డిజిటల్ పోలీస్ పోర్టల్",
            officialSourceUrl = "https://digitalpolice.gov.in/",
            lastCheckedDate = LAST_VERIFIED_DATE,
            upcomingStageNote = "తెలుగు/హిందీ/ఆంగ్ల ఫాంట్లతో PDF ఫిర్యాదు బిల్డర్ దశ 8లో ప్రారంభమవుతుంది."
        )
    }
}
