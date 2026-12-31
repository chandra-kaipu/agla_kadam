package com.aglakadam.app.core.model

enum class AppErrorKind {
    NO_INTERNET,
    BAD_PHOTO,
    UNHEARD_SPEECH,
    MODEL_FAILURE,
    PERMISSION_DENIED
}

data class AppErrorRecovery(
    val kind: AppErrorKind,
    val title: String,
    val message: String,
    val spokenNextStep: String
)

object AppErrorCatalog {
    fun build(
        kind: AppErrorKind,
        language: AppLanguage,
        detail: String = ""
    ): AppErrorRecovery = when (language) {
        AppLanguage.ENGLISH -> english(kind, detail)
        AppLanguage.HINDI -> hindi(kind, detail)
        AppLanguage.TELUGU -> telugu(kind, detail)
    }

    private fun english(kind: AppErrorKind, detail: String): AppErrorRecovery = when (kind) {
        AppErrorKind.NO_INTERNET -> AppErrorRecovery(
            kind = kind,
            title = "No Internet Connection",
            message = "You are offline. You can still use built-in form guides, rupee word converter, mock test, and offline complaint PDF.",
            spokenNextStep = "No internet connection. Please check mobile data or Wi-Fi, or tap Continue Offline Guide."
        )
        AppErrorKind.BAD_PHOTO -> AppErrorRecovery(
            kind = kind,
            title = "Photo Is Too Blurry or Dark",
            message = "Could not clearly read the blank form boxes. Move into bright light, hold steady, and scan again.",
            spokenNextStep = "The photo is blurry or dark. Move into brighter light and tap Rescan Form."
        )
        AppErrorKind.UNHEARD_SPEECH -> AppErrorRecovery(
            kind = kind,
            title = "Could Not Hear Clearly",
            message = "Speak slowly near the phone microphone, or type your answer using the large keypad below.",
            spokenNextStep = "I could not hear clearly. Please tap Speak Again and speak slowly, or type your answer below."
        )
        AppErrorKind.MODEL_FAILURE -> AppErrorRecovery(
            kind = kind,
            title = "Form Reader Busy",
            message = "The cloud AI helper could not finish reading right now${if (detail.isNotBlank()) " ($detail)" else ""}. You can retry, use offline template guide, or ask counter staff.",
            spokenNextStep = "The form helper is busy right now. Please tap Try Again, use the offline guide, or ask counter staff."
        )
        AppErrorKind.PERMISSION_DENIED -> AppErrorRecovery(
            kind = kind,
            title = "Permission Turned Off",
            message = "Camera or Microphone access is turned off. Open App Settings to allow it, or type using the keypad.",
            spokenNextStep = "Permission is turned off. Tap Open App Settings to turn it on, or type your answer using the keypad."
        )
    }

    private fun hindi(kind: AppErrorKind, detail: String): AppErrorRecovery = when (kind) {
        AppErrorKind.NO_INTERNET -> AppErrorRecovery(
            kind = kind,
            title = "इंटरनेट नहीं है",
            message = "आप ऑफलाइन हैं। फिर भी आप ऑफलाइन फॉर्म गाइड, रुपये शब्द कनवर्टर, मॉक टेस्ट और शिकायत PDF उपयोग कर सकते हैं।",
            spokenNextStep = "इंटरनेट नहीं है। कृपया मोबाइल डेटा जांचें या ऑफलाइन गाइड चुनें।"
        )
        AppErrorKind.BAD_PHOTO -> AppErrorRecovery(
            kind = kind,
            title = "फोटो धुंधली या अंधेरी है",
            message = "फॉर्म के बॉक्स साफ नहीं दिखे। अच्छी रोशनी में जाकर फिर से स्कैन करें।",
            spokenNextStep = "फोटो साफ नहीं है। रोशनी में जाकर दोबारा स्कैन दबाएं।"
        )
        AppErrorKind.UNHEARD_SPEECH -> AppErrorRecovery(
            kind = kind,
            title = "आवाज़ साफ सुनाई नहीं दी",
            message = "माइक के पास धीरे से बोलें, या नीचे बड़े कीपैड से लिखें।",
            spokenNextStep = "आवाज़ साफ सुनाई नहीं दी। दोबारा बोलें दबाएं या नीचे टाइप करें।"
        )
        AppErrorKind.MODEL_FAILURE -> AppErrorRecovery(
            kind = kind,
            title = "AI सहायक व्यस्त है",
            message = "अभी क्लाउड AI फॉर्म नहीं पढ़ सका। दोबारा कोशिश करें, ऑफलाइन गाइड चुनें, या काउंटर कर्मचारी से पूछें।",
            spokenNextStep = "AI सहायक अभी उपलब्ध नहीं है। दोबारा कोशिश करें या ऑफलाइन गाइड इस्तेमाल करें।"
        )
        AppErrorKind.PERMISSION_DENIED -> AppErrorRecovery(
            kind = kind,
            title = "अनुमति बंद है",
            message = "कैमरा या माइक की अनुमति बंद है। सेटिंग्स से चालू करें या कीपैड से लिखें।",
            spokenNextStep = "अनुमति बंद है। ऐप सेटिंग्स खोलें या नीचे टाइप करें।"
        )
    }

    private fun telugu(kind: AppErrorKind, detail: String): AppErrorRecovery = when (kind) {
        AppErrorKind.NO_INTERNET -> AppErrorRecovery(
            kind = kind,
            title = "ఇంటర్నెట్ కనెక్షన్ లేదు",
            message = "మీరు ఆఫ్‌లైన్‌లో ఉన్నారు. అయినా ఆఫ్‌లైన్ గైడ్, రూపాయి పదాలు, మాక్ టెస్ట్ మరియు ఫిర్యాదు PDF వాడవచ్చు.",
            spokenNextStep = "ఇంటర్నెట్ లేదు. దయచేసి డేటా చెక్ చేయండి లేదా ఆఫ్‌లైన్ గైడ్ ఎంచుకోండి."
        )
        AppErrorKind.BAD_PHOTO -> AppErrorRecovery(
            kind = kind,
            title = "ఫోటో మసకగా లేదా చీకటిగా ఉంది",
            message = "ఫారం గడులు స్పష్టంగా కనిపించలేదు. మంచి వెలుతురులో మళ్ళీ స్కాన్ చేయండి.",
            spokenNextStep = "ఫోటో స్పష్టంగా లేదు. వెలుతురులో మళ్ళీ స్కాన్ చేయండి."
        )
        AppErrorKind.UNHEARD_SPEECH -> AppErrorRecovery(
            kind = kind,
            title = "మాట స్పష్టంగా వినిపించలేదు",
            message = "మైక్ దగ్గర నెమ్మదిగా మాట్లాడండి, లేదా క్రింది పెద్ద కీప్యాడ్‌తో టైప్ చేయండి.",
            spokenNextStep = "మాట స్పష్టంగా వినిపించలేదు. మళ్ళీ మాట్లాడండి నొక్కండి లేదా టైప్ చేయండి."
        )
        AppErrorKind.MODEL_FAILURE -> AppErrorRecovery(
            kind = kind,
            title = "AI సహాయకుడు బిజీగా ఉన్నాడు",
            message = "ప్రస్తుతం క్లౌడ్ AI ఫారాన్ని చదవలేకపోయింది. మళ్ళీ ప్రయత్నించండి, ఆఫ్‌లైన్ గైడ్ వాడండి, లేదా సిబ్బందిని అడగండి.",
            spokenNextStep = "AI సహాయకుడు ఇప్పుడు అందుబాటులో లేదు. మళ్ళీ ప్రయత్నించండి లేదా ఆఫ్‌లైన్ గైడ్ వాడండి."
        )
        AppErrorKind.PERMISSION_DENIED -> AppErrorRecovery(
            kind = kind,
            title = "అనుమతి ఆఫ్‌లో ఉంది",
            message = "కెమెరా లేదా మైక్రోఫోన్ అనుమతి ఆఫ్‌లో ఉంది. సెట్టింగ్స్‌లో ఆన్ చేయండి లేదా కీప్యాడ్ వాడండి.",
            spokenNextStep = "అనుమతి ఆఫ్‌లో ఉంది. యాప్ సెట్టింగ్స్ తెరిచి ఆన్ చేయండి లేదా టైప్ చేయండి."
        )
    }
}
