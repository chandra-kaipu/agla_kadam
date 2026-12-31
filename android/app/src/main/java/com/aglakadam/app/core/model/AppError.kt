package com.aglakadam.app.core.model

enum class AppErrorKind {
    NO_INTERNET,
    SERVER_UNREACHABLE,
    BACKEND_NOT_CONFIGURED,
    BACKEND_BUSY,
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
            message = "You are offline. Turn on mobile data or Wi-Fi, or continue with our general guide below.",
            spokenNextStep = "No internet connection. Please check mobile data or Wi-Fi, or tap Continue Offline Guide."
        )
        AppErrorKind.SERVER_UNREACHABLE -> AppErrorRecovery(
            kind = kind,
            title = "Server Not Reachable",
            message = "Could not reach the form reading service. Please check your connection and try again shortly.",
            spokenNextStep = "The form reading server cannot be reached right now. Please try again in a moment."
        )
        AppErrorKind.BACKEND_NOT_CONFIGURED -> AppErrorRecovery(
            kind = kind,
            title = "Cloud Reading Not Ready",
            message = "The cloud form reader is not configured on the server yet. Please use general guidance or ask counter staff.",
            spokenNextStep = "Cloud form reading is not ready on the server right now. You can continue with general guidance or ask counter staff."
        )
        AppErrorKind.BACKEND_BUSY -> AppErrorRecovery(
            kind = kind,
            title = "Form Reader Busy",
            message = "Too many people are using the form reader right now. Wait a moment and tap Retry, or ask counter staff.",
            spokenNextStep = "The form reader is busy right now. Please wait a few seconds and try again."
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
            title = "Could Not Read This Form",
            message = "The helper could not read the form cleanly just now. You can scan again or ask counter staff.",
            spokenNextStep = "I could not read the form right now. Please try scanning again or ask counter staff."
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
            message = "आप ऑफलाइन हैं। कृपया मोबाइल डेटा या वाई-फाई चालू करें, या नीचे सामान्य मदद देखें।",
            spokenNextStep = "इंटरनेट नहीं है। कृपया मोबाइल डेटा जांचें या सामान्य गाइड चुनें।"
        )
        AppErrorKind.SERVER_UNREACHABLE -> AppErrorRecovery(
            kind = kind,
            title = "सर्वर से संपर्क नहीं हो सका",
            message = "फॉर्म पढ़ने वाले सर्वर तक अभी जुड़ाव नहीं हो पाया। कृपया थोड़ी देर बाद फिर से कोशिश करें।",
            spokenNextStep = "अभी सर्वर से जुड़ाव नहीं हो पा रहा है। कृपया कुछ समय बाद फिर कोशिश करें।"
        )
        AppErrorKind.BACKEND_NOT_CONFIGURED -> AppErrorRecovery(
            kind = kind,
            title = "क्लाउड रीडर तैयार नहीं है",
            message = "सर्वर पर क्लाउड AI सेटअप अभी पूरा नहीं है। कृपया सामान्य जानकारी देखें या काउंटर कर्मचारी से पूछें।",
            spokenNextStep = "क्लाउड फॉर्म रीडर अभी तैयार नहीं है। कृपया काउंटर कर्मचारी से मदद लें।"
        )
        AppErrorKind.BACKEND_BUSY -> AppErrorRecovery(
            kind = kind,
            title = "फॉर्म रीडर व्यस्त है",
            message = "अभी बहुत अनुरोध आ रहे हैं। कृपया एक मिनट रुककर दोबारा कोशिश करें।",
            spokenNextStep = "फॉर्म रीडर अभी व्यस्त है। कृपया कुछ सेकंड रुककर दोबारा कोशिश करें।"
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
            title = "फॉर्म पढ़ा नहीं जा सका",
            message = "अभी फॉर्म साफ पढ़ा नहीं जा सका। कृपया दोबारा स्कैन करें या काउंटर कर्मचारी से पूछें।",
            spokenNextStep = "अभी फॉर्म पढ़ा नहीं जा सका। कृपया दोबारा कोशिश करें या काउंटर कर्मचारी से पूछें।"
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
            message = "మీరు ఆఫ్‌లైన్‌లో ఉన్నారు. మొబైల్ డేటా లేదా వై-ఫై ఆన్ చేయండి, లేదా సాధారణ మార్గదర్శి చూడండి.",
            spokenNextStep = "ఇంటర్నెట్ లేదు. దయచేసి డేటా చెక్ చేయండి లేదా ఆఫ్‌లైన్ గైడ్ ఎంచుకోండి."
        )
        AppErrorKind.SERVER_UNREACHABLE -> AppErrorRecovery(
            kind = kind,
            title = "సర్వర్ అందుబాటులో లేదు",
            message = "ఫారం చదివే సర్వర్‌కు కనెక్ట్ కాలేకపోయాము. దయచేసి కాసేపటి తర్వాత మళ్ళీ ప్రయత్నించండి.",
            spokenNextStep = "ఫారం చదివే సర్వర్ ఇప్పుడు అందుబాటులో లేదు. కాసేపటి తర్వాత మళ్ళీ ప్రయత్నించండి."
        )
        AppErrorKind.BACKEND_NOT_CONFIGURED -> AppErrorRecovery(
            kind = kind,
            title = "క్లౌడ్ రీడర్ సిద్ధంగా లేదు",
            message = "సర్వర్‌లో క్లౌడ్ AI సెటప్ ఇంకా పూర్తి కాలేదు. సాధారణ మార్గదర్శి వాడండి లేదా కౌంటర్ సిబ్బందిని అడగండి.",
            spokenNextStep = "క్లౌడ్ ఫారం రీడర్ ఇంకా సిద్ధంగా లేదు. దయచేసి కౌంటర్ సిబ్బంది సహాయం తీసుకోండి."
        )
        AppErrorKind.BACKEND_BUSY -> AppErrorRecovery(
            kind = kind,
            title = "ఫారం రీడర్ బిజీగా ఉంది",
            message = "ప్రస్తుతం చాలా మంది ఉపయోగిస్తున్నారు. కొన్ని సెకన్లు ఆగి మళ్ళీ ప్రయత్నించండి.",
            spokenNextStep = "ఫారం రీడర్ ఇప్పుడు బిజీగా ఉంది. కాసేపు ఆగి మళ్ళీ ప్రయత్నించండి."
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
            title = "ఫారాన్ని చదవలేకపోయాము",
            message = "ప్రస్తుతం ఫారం స్పష్టంగా చదవలేకపోయాము. మళ్ళీ ప్రయత్నించండి లేదా కౌంటర్ సిబ్బందిని అడగండి.",
            spokenNextStep = "ప్రస్తుతం ఫారం చదవలేకపోయాము. మళ్ళీ ప్రయత్నించండి లేదా సిబ్బందిని అడగండి."
        )
        AppErrorKind.PERMISSION_DENIED -> AppErrorRecovery(
            kind = kind,
            title = "అనుమతి ఆఫ్‌లో ఉంది",
            message = "కెమెరా లేదా మైక్రోఫోన్ అనుమతి ఆఫ్‌లో ఉంది. సెట్టింగ్స్‌లో ఆన్ చేయండి లేదా కీప్యాడ్ వాడండి.",
            spokenNextStep = "అనుమతి ఆఫ్‌లో ఉంది. యాప్ సెట్టింగ్స్ తెరిచి ఆన్ చేయండి లేదా టైప్ చేయండి."
        )
    }
}
