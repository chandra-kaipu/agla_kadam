package com.aglakadam.app.core.data.catalog

import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.FormAnalysisSource
import com.aglakadam.app.core.model.NormalizedBox
import com.aglakadam.app.core.model.ServiceDestination

/**
 * Built-in general checklists and the sample practice slip template.
 * Templates are flagged as GENERAL_OFFLINE_GUIDANCE unless explicitly requested
 * for the synthetic practice slip (isPracticeSlip = true).
 */
object OfflineFormTemplates {

    fun templateForService(
        destination: ServiceDestination,
        language: AppLanguage,
        formNameOverride: String? = null,
        isPracticeSlip: Boolean = false
    ): FormAnalysisResponse {
        if (isPracticeSlip) {
            return sampleBankDepositTemplate(
                language = language,
                overrideName = formNameOverride,
                analysisSource = FormAnalysisSource.PRACTICE_SAMPLE_TEMPLATE
            )
        }
        return when (destination) {
            ServiceDestination.BANK_DEPOSIT,
            ServiceDestination.BANK_CAMERA -> sampleBankDepositTemplate(
                language = language,
                overrideName = formNameOverride,
                analysisSource = FormAnalysisSource.GENERAL_OFFLINE_GUIDANCE
            )
            ServiceDestination.BANK_BORROW -> bankBorrowTemplate(language, formNameOverride)
            ServiceDestination.BANK_TRANSFER -> bankTransferTemplate(language, formNameOverride)
            ServiceDestination.CAR_LEARNER_LICENSE,
            ServiceDestination.CAR_DL_RENEWAL -> rtoForm2Template(destination, language, formNameOverride)
            ServiceDestination.CAR_OWNERSHIP_TRANSFER -> rtoOwnershipTemplate(language, formNameOverride)
            ServiceDestination.POLICE_LOST_ITEM,
            ServiceDestination.POLICE_WRITTEN_COMPLAINT -> policeApplicationTemplate(destination, language, formNameOverride)
        }
    }

    private fun sampleBankDepositTemplate(
        language: AppLanguage,
        overrideName: String?,
        analysisSource: FormAnalysisSource
    ): FormAnalysisResponse {
        // Coordinates aligned to SampleBlankFormGenerator.createPracticeBlankBankSlip(page=1)
        val boxes = listOf(
            Triple("f1", NormalizedBox(175, 83, 230, 916), "date"),
            Triple("f2", NormalizedBox(287, 83, 341, 916), "text"),
            Triple("f3", NormalizedBox(398, 83, 452, 916), "text"),
            Triple("f4", NormalizedBox(510, 83, 564, 916), "account_number"),
            Triple("f5", NormalizedBox(621, 83, 675, 916), "amount_rupees"),
            Triple("f6", NormalizedBox(733, 83, 787, 916), "text"),
            Triple("f7", NormalizedBox(844, 83, 898, 916), "signature")
        )
        val labels = when (language) {
            AppLanguage.ENGLISH -> listOf(
                "Date (DD/MM/YYYY)" to "Speak or type today's date.",
                "Bank Branch Name" to "Speak your bank branch name.",
                "Account Holder Full Name" to "Speak your full name as printed on your passbook.",
                "Account Number" to "Speak or type your bank account number. We do not save it on this phone.",
                "Amount in Rupees (₹)" to "Say or type the amount in digits.",
                "Amount in Words" to "Confirm the amount in English words to copy onto the paper.",
                "Depositor Signature" to "Sign your name here at the bank counter."
            )
            AppLanguage.HINDI -> listOf(
                "तारीख (DD/MM/YYYY)" to "आज की तारीख बोलें या लिखें।",
                "बैंक शाखा का नाम" to "अपनी बैंक शाखा का नाम बोलें।",
                "खाताधारक का पूरा नाम" to "पासबुक में लिखा अपना पूरा नाम बोलें।",
                "खाता नंबर" to "अपना खाता नंबर बोलें या टाइप करें। यह फोन में सेव नहीं होगा।",
                "रकम ₹ में" to "अंकों में रकम बोलें या टाइप करें।",
                "रकम शब्दों में" to "कागज़ पर लिखने के लिए अंग्रेजी शब्दों में रकम जांचें।",
                "जमाकर्ता के हस्ताक्षर" to "काउंटर पर यहाँ अपने हस्ताक्षर करें।"
            )
            AppLanguage.TELUGU -> listOf(
                "తేదీ (DD/MM/YYYY)" to "ఈరోజు తేదీ చెప్పండి లేదా టైప్ చేయండి.",
                "బ్యాంక్ బ్రాంచ్ పేరు" to "మీ బ్యాంక్ బ్రాంచ్ పేరు చెప్పండి.",
                "ఖాతాదారు పూర్తి పేరు" to "పాస్‌బుక్‌లో ఉన్నట్లు మీ పూర్తి పేరు చెప్పండి.",
                "ఖాతా నంబర్" to "మీ ఖాతా నంబర్ చెప్పండి లేదా టైప్ చేయండి. ఇది ఫోన్‌లో సేవ్ కాదు.",
                "మొత్తం రూపాయలలో (₹)" to "మొత్తాన్ని అంకెలలో చెప్పండి లేదా టైప్ చేయండి.",
                "మొత్తం పదాలలో" to "కాగితంపై రాయడానికి ఆంగ్ల పదాలను నిర్ధారించండి.",
                "డిపాజిటర్ సంతకం" to "బ్యాంక్ కౌంటర్ వద్ద ఇక్కడ సంతకం చేయండి."
            )
        }
        val fields = boxes.mapIndexed { idx, (fid, box, kind) ->
            DetectedFormField(
                fieldId = fid,
                fieldName = labels[idx].first,
                page = 1,
                box = box,
                instruction = labels[idx].second,
                confidence = 0.94f,
                inputKind = kind
            )
        }
        return FormAnalysisResponse(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: "Bank Deposit Slip",
            category = "BANK",
            totalPages = 1,
            overallConfidence = 0.94f,
            fields = fields,
            needsRescan = false,
            sourceUrl = "https://www.rbi.org.in/",
            lastCheckedDate = ServiceChecklistCatalog.LAST_VERIFIED_DATE,
            analysisSource = analysisSource
        )
    }

    private fun bankBorrowTemplate(language: AppLanguage, overrideName: String?): FormAnalysisResponse {
        val names = when (language) {
            AppLanguage.ENGLISH -> listOf(
                Triple("Applicant Full Name", "Speak your full name as on your Aadhaar and passbook.", "text"),
                Triple("Loan Amount Needed (₹)", "Tap Say Amount or enter digits to see Indian words.", "amount_rupees"),
                Triple("Purpose of Loan", "Say why you need this loan (e.g. Medical, Gold, Pensioner need, Home repair).", "text"),
                Triple("Home Address", "Speak or use your saved local address.", "text"),
                Triple("Applicant Signature", "Sign only after confirming interest rate with the bank officer.", "signature")
            )
            AppLanguage.HINDI -> listOf(
                Triple("आवेदक का पूरा नाम", "आधार और पासबुक के अनुसार अपना पूरा नाम बोलें।", "text"),
                Triple("लोन की राशि (₹)", "राशि बोलें या अंकों में दर्ज करें ताकि शब्द दिखें।", "amount_rupees"),
                Triple("लोन का उद्देश्य", "बताएं कि लोन किस काम के लिए चाहिए (जैसे इलाज, घर मरम्मत, खेती)।", "text"),
                Triple("घर का पता", "अपना घर का पता बोलें या सेव विवरण से भरें।", "text"),
                Triple("आवेदक के हस्ताक्षर", "ब्याज दर समझने के बाद ही यहाँ हस्ताक्षर करें।", "signature")
            )
            AppLanguage.TELUGU -> listOf(
                Triple("దరఖాస్తుదారు పూర్తి పేరు", "ఆధార్ మరియు పాస్‌బుక్ ప్రకారం పూర్తి పేరు చెప్పండి.", "text"),
                Triple("కావలసిన లోన్ మొత్తం (₹)", "మొత్తం చెప్పండి లేదా అంకెలు నమోదు చేయండి.", "amount_rupees"),
                Triple("లోన్ అవసరం (కారణం)", "లోన్ ఎందుకు అవసరమో చెప్పండి (వైద్యం, ఇంటి మరమ్మత్తు, వ్యవసాయం).", "text"),
                Triple("ఇంటి చిరునామా", "మీ ఇంటి చిరునామా చెప్పండి లేదా సేవ్ చేసినది వాడండి.", "text"),
                Triple("దరఖాస్తుదారు సంతకం", "వడ్డీ రేటు తెలుసుకున్న తర్వాత మాత్రమే ఇక్కడ సంతకం చేయండి.", "signature")
            )
        }
        return buildSequentialTemplate(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: "Loan Application Form",
            category = "BANK",
            sourceUrl = "https://www.rbi.org.in/",
            items = names
        )
    }

    private fun bankTransferTemplate(language: AppLanguage, overrideName: String?): FormAnalysisResponse {
        val items = when (language) {
            AppLanguage.ENGLISH -> listOf(
                Triple("Remitter (Your) Name", "Speak your name as printed on your bank passbook.", "text"),
                Triple("Beneficiary Name", "Speak the full name of the person receiving money.", "text"),
                Triple("Beneficiary Account Number", "Speak or enter the account number — we will read back every digit.", "account_number"),
                Triple("Beneficiary IFSC Code", "Speak or type the 11-character IFSC code (e.g. SBIN0001234).", "ifsc"),
                Triple("Transfer Amount (₹)", "Speak or type the amount in rupees.", "amount_rupees"),
                Triple("Depositor Signature", "Sign here at the NEFT / RTGS bank counter.", "signature")
            )
            AppLanguage.HINDI -> listOf(
                Triple("भेजने वाले (आपका) नाम", "पासबुक के अनुसार अपना नाम बोलें।", "text"),
                Triple("पाने वाले का नाम", "जिसे पैसे भेजने हैं उसका पूरा नाम बोलें।", "text"),
                Triple("पाने वाले का खाता नंबर", "खाता नंबर बोलें या लिखें — हर अंक दोबारा सुनाया जाएगा।", "account_number"),
                Triple("IFSC कोड", "11 अक्षरों का IFSC कोड बोलें या लिखें (जैसे SBIN0001234)।", "ifsc"),
                Triple("भेजने की राशि (₹)", "रकम बोलें या लिखें।", "amount_rupees"),
                Triple("हस्ताक्षर", "NEFT/RTGS काउंटर पर यहाँ हस्ताक्षर करें।", "signature")
            )
            AppLanguage.TELUGU -> listOf(
                Triple("పంపేవారి (మీ) పేరు", "పాస్‌బుక్ ప్రకారం మీ పేరు చెప్పండి.", "text"),
                Triple("అందుకునేవారి పేరు", "డబ్బు పొందేవారి పూర్తి పేరు చెప్పండి.", "text"),
                Triple("అందుకునేవారి ఖాతా నంబర్", "ఖాతా నంబర్ చెప్పండి లేదా టైప్ చేయండి — ప్రతి అంకె చదివి వినిపిస్తాము.", "account_number"),
                Triple("IFSC కోడ్", "11 అక్షరాల IFSC కోడ్ చెప్పండి లేదా టైప్ చేయండి (ఉదా. SBIN0001234).", "ifsc"),
                Triple("బదిలీ మొత్తం (₹)", "మొత్తం రూపాయలలో చెప్పండి లేదా టైప్ చేయండి.", "amount_rupees"),
                Triple("సంతకం", "NEFT / RTGS కౌంటర్ వద్ద ఇక్కడ సంతకం చేయండి.", "signature")
            )
        }
        return buildSequentialTemplate(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: "NEFT / RTGS Transfer Slip",
            category = "BANK",
            sourceUrl = "https://www.rbi.org.in/",
            items = items
        )
    }

    private fun rtoForm2Template(
        dest: ServiceDestination,
        language: AppLanguage,
        overrideName: String?
    ): FormAnalysisResponse {
        val defaultTitle = if (dest == ServiceDestination.CAR_LEARNER_LICENSE) "RTO Form 2 (Learner License)" else "RTO Form 2 (DL Renewal)"
        val items = when (language) {
            AppLanguage.ENGLISH -> listOf(
                Triple("Applicant Full Name", "Speak your full name as on your Aadhaar.", "text"),
                Triple("Father / Spouse Name", "Speak your father or spouse name.", "text"),
                Triple("Date of Birth", "Speak or enter your date of birth (DD/MM/YYYY).", "date"),
                Triple("Present Address", "Speak your residential address with PIN code.", "text"),
                Triple("Applicant Signature", "Sign at the bottom of Form 2 (attach Form 1A if age 40+).", "signature")
            )
            AppLanguage.HINDI -> listOf(
                Triple("आवेदक का पूरा नाम", "आधार के अनुसार पूरा नाम बोलें।", "text"),
                Triple("पिता / पति-पत्नी का नाम", "पिता या पति/पत्नी का नाम बोलें।", "text"),
                Triple("जन्म तिथि", "जन्म तिथि बोलें या लिखें (DD/MM/YYYY)।", "date"),
                Triple("वर्तमान पता", "पिन कोड सहित पता बोलें।", "text"),
                Triple("आवेदक के हस्ताक्षर", "फॉर्म 2 के नीचे हस्ताक्षर करें (40+ उम्र में फॉर्म 1A साथ लगाएं)।", "signature")
            )
            AppLanguage.TELUGU -> listOf(
                Triple("దరఖాస్తుదారు పూర్తి పేరు", "ఆధార్ ప్రకారం పూర్తి పేరు చెప్పండి.", "text"),
                Triple("తండ్రి / జీవిత భాగస్వామి పేరు", "తండ్రి లేదా జీవిత భాగస్వామి పేరు చెప్పండి.", "text"),
                Triple("పుట్టిన తేదీ", "పుట్టిన తేదీ చెప్పండి లేదా టైప్ చేయండి (DD/MM/YYYY).", "date"),
                Triple("ప్రస్తుత చిరునామా", "పిన్ కోడ్‌తో చిరునామా చెప్పండి.", "text"),
                Triple("సంతకం", "ఫారం 2 క్రింద సంతకం చేయండి (40+ వయస్సు ఉంటే ఫారం 1A జతచేయండి).", "signature")
            )
        }
        return buildSequentialTemplate(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: defaultTitle,
            category = "CAR",
            sourceUrl = "https://sarathi.parivahan.gov.in/",
            items = items
        )
    }

    private fun rtoOwnershipTemplate(language: AppLanguage, overrideName: String?): FormAnalysisResponse {
        val items = when (language) {
            AppLanguage.ENGLISH -> listOf(
                Triple("Vehicle Registration Number", "Speak or enter vehicle RC number (e.g. TS09AB1234).", "text"),
                Triple("Seller Full Name", "Speak the registered owner (seller) name on the RC.", "text"),
                Triple("Buyer Full Name", "Speak the buyer's full name as on Aadhaar.", "text"),
                Triple("Buyer Address", "Speak the buyer's full residential address.", "text"),
                Triple("Seller & Buyer Signatures", "Seller signs Form 29 (2 copies); both sign Form 30.", "signature")
            )
            AppLanguage.HINDI -> listOf(
                Triple("वाहन नंबर (RC नंबर)", "गाड़ी का नंबर बोलें या लिखें।", "text"),
                Triple("विक्रेता का पूरा नाम", "RC पर दर्ज मालिक का नाम बोलें।", "text"),
                Triple("खरीदार का पूरा नाम", "आधार के अनुसार खरीदार का नाम बोलें।", "text"),
                Triple("खरीदार का पता", "खरीदार का पूरा पता बोलें।", "text"),
                Triple("हस्ताक्षर स्थान", "फॉर्म 29 (2 प्रतियां) पर विक्रेता और फॉर्म 30 पर दोनों हस्ताक्षर करें।", "signature")
            )
            AppLanguage.TELUGU -> listOf(
                Triple("వాహన నంబర్ (RC నంబర్)", "వాహనం రిజిస్ట్రేషన్ నంబర్ చెప్పండి.", "text"),
                Triple("విక్రేత పూర్తి పేరు", "RC పై ఉన్న యజమాని పేరు చెప్పండి.", "text"),
                Triple("కొనుగోలుదారు పూర్తి పేరు", "ఆధార్ ప్రకారం కొనుగోలుదారు పేరు చెప్పండి.", "text"),
                Triple("కొనుగోలుదారు చిరునామా", "కొనుగోలుదారు పూర్తి చిరునామా చెప్పండి.", "text"),
                Triple("సంతకాలు", "ఫారం 29 (2 కాపీలు) పై విక్రేత, ఫారం 30 పై ఇద్దరూ సంతకం చేయండి.", "signature")
            )
        }
        return buildSequentialTemplate(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: "Form 29 / 30 Ownership Transfer",
            category = "CAR",
            sourceUrl = "https://vahan.parivahan.gov.in/",
            items = items
        )
    }

    private fun policeApplicationTemplate(
        dest: ServiceDestination,
        language: AppLanguage,
        overrideName: String?
    ): FormAnalysisResponse {
        val defaultTitle = if (dest == ServiceDestination.POLICE_LOST_ITEM) "Lost Item Report" else "Written Complaint"
        val items = when (language) {
            AppLanguage.ENGLISH -> listOf(
                Triple("Police Station Name", "Speak the nearest police station name.", "text"),
                Triple("Applicant Name", "Speak your full name.", "text"),
                Triple("Date & Place", "Speak when and where the item was lost or incident happened.", "text"),
                Triple("Details in Your Words", "Speak clearly what happened — we keep only your exact words.", "text"),
                Triple("Applicant Signature", "Sign at the bottom of your printed letter.", "signature")
            )
            AppLanguage.HINDI -> listOf(
                Triple("थाने का नाम", "नज़दीकी पुलिस थाने का नाम बोलें।", "text"),
                Triple("आवेदक का नाम", "अपना पूरा नाम बोलें।", "text"),
                Triple("तारीख और स्थान", "घटना या सामान खोने की तारीख और जगह बोलें।", "text"),
                Triple("आपके शब्दों में विवरण", "जो हुआ उसे साफ बोलें — सिर्फ आपके शब्द लिखे जाएंगे।", "text"),
                Triple("आवेदक के हस्ताक्षर", "प्रिंट के नीचे हस्ताक्षर करें।", "signature")
            )
            AppLanguage.TELUGU -> listOf(
                Triple("పోలీస్ స్టేషన్ పేరు", "సమీప పోలీస్ స్టేషన్ పేరు చెప్పండి.", "text"),
                Triple("దరఖాస్తుదారు పేరు", "మీ పూర్తి పేరు చెప్పండి.", "text"),
                Triple("తేదీ & స్థలం", "ఎప్పుడు, ఎక్కడ జరిగిందో చెప్పండి.", "text"),
                Triple("మీ మాటల్లో వివరాలు", "జరిగిన విషయం స్పష్టంగా చెప్పండి — మీ మాటలే వ్రాయబడతాయి.", "text"),
                Triple("దరఖాస్తుదారు సంతకం", "ప్రింట్ తీసుకున్న లేఖ క్రింద సంతకం చేయండి.", "signature")
            )
        }
        return buildSequentialTemplate(
            formName = overrideName?.takeIf { it.isNotBlank() } ?: defaultTitle,
            category = "POLICE_STATION",
            sourceUrl = "https://digitalpolice.gov.in/",
            items = items
        )
    }

    private fun buildSequentialTemplate(
        formName: String,
        category: String,
        sourceUrl: String,
        items: List<Triple<String, String, String>>
    ): FormAnalysisResponse {
        val count = items.size.coerceAtLeast(1)
        val band = 720 / count
        val fields = items.mapIndexed { idx, (label, instruction, kind) ->
            val top = 160 + idx * band
            val bottom = (top + band - 24).coerceAtMost(960)
            DetectedFormField(
                fieldId = "f${idx + 1}",
                fieldName = label,
                page = 1,
                box = NormalizedBox(ymin = top, xmin = 80, ymax = bottom, xmax = 920),
                instruction = instruction,
                confidence = 0.88f,
                inputKind = kind
            )
        }
        return FormAnalysisResponse(
            formName = formName,
            category = category,
            totalPages = 1,
            overallConfidence = 0.88f,
            fields = fields,
            needsRescan = false,
            sourceUrl = sourceUrl,
            lastCheckedDate = ServiceChecklistCatalog.LAST_VERIFIED_DATE,
            analysisSource = FormAnalysisSource.GENERAL_OFFLINE_GUIDANCE
        )
    }
}
