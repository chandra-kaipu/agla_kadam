package com.aglakadam.app.core.data.catalog

import com.aglakadam.app.core.model.AppLanguage

enum class RoadSignKind {
    NONE,
    STOP,
    NO_ENTRY,
    SPEED_LIMIT_50,
    SCHOOL_AHEAD,
    ZEBRA_CROSSING,
    ONE_WAY,
    NO_PARKING,
    U_TURN_PROHIBITED,
    NARROW_BRIDGE,
    HOSPITAL
}

data class LearnerQuestion(
    val id: String,
    val sign: RoadSignKind,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

/**
 * Official-style Learner License practice question bank aligned to MoRTH / Sarathi Parivahan
 * traffic signs and Rules of the Road Regulations (pass threshold: 9/15 = 60%).
 */
object LearnerLicenseQuestionBank {

    const val SOURCE_URL = "https://sarathi.parivahan.gov.in/"
    const val LAST_CHECKED_DATE = "2026-12-10"
    const val PASS_THRESHOLD_OUT_OF_15 = 9

    fun getQuestions(language: AppLanguage): List<LearnerQuestion> = when (language) {
        AppLanguage.ENGLISH -> englishQuestions
        AppLanguage.HINDI -> hindiQuestions
        AppLanguage.TELUGU -> teluguQuestions
    }

    private val englishQuestions = listOf(
        LearnerQuestion(
            id = "q1",
            sign = RoadSignKind.STOP,
            question = "What does this octagonal red sign mean?",
            options = listOf("Stop completely before entering", "Slow down and honk", "Parking allowed"),
            correctIndex = 0,
            explanation = "The octagonal red STOP sign means you must come to a complete stop."
        ),
        LearnerQuestion(
            id = "q2",
            sign = RoadSignKind.NO_ENTRY,
            question = "What does a red circle with a white horizontal bar mean?",
            options = listOf("One-way exit", "No Entry for vehicles", "Speed limit ahead"),
            correctIndex = 1,
            explanation = "Vehicles are prohibited from entering past a No Entry sign."
        ),
        LearnerQuestion(
            id = "q3",
            sign = RoadSignKind.SPEED_LIMIT_50,
            question = "What does a red circle showing 50 mean?",
            options = listOf("Minimum speed 50 km/h", "Maximum speed limit 50 km/h", "Distance 50 km"),
            correctIndex = 1,
            explanation = "Do not drive faster than 50 km/h."
        ),
        LearnerQuestion(
            id = "q4",
            sign = RoadSignKind.SCHOOL_AHEAD,
            question = "What does a triangle showing children crossing mean?",
            options = listOf("Playground closed", "School ahead — drive slowly", "Pedestrians prohibited"),
            correctIndex = 1,
            explanation = "Warning triangle for a school zone; slow down and watch for children."
        ),
        LearnerQuestion(
            id = "q5",
            sign = RoadSignKind.ZEBRA_CROSSING,
            question = "At a pedestrian zebra crossing, who gets priority?",
            options = listOf("Cars and buses", "Pedestrians crossing the road", "Two-wheelers"),
            correctIndex = 1,
            explanation = "Drivers must stop and yield to pedestrians on a zebra crossing."
        ),
        LearnerQuestion(
            id = "q6",
            sign = RoadSignKind.U_TURN_PROHIBITED,
            question = "What does a crossed U-arrow inside a red circle mean?",
            options = listOf("U-Turn is compulsory", "U-Turn is prohibited", "Turn left only"),
            correctIndex = 1,
            explanation = "Making a U-turn is strictly prohibited here."
        ),
        LearnerQuestion(
            id = "q7",
            sign = RoadSignKind.NO_PARKING,
            question = "What does a red circle with a crossed letter 'P' mean?",
            options = listOf("Parking zone", "Petrol pump ahead", "No Parking"),
            correctIndex = 2,
            explanation = "Parking a vehicle is not allowed in a No Parking zone."
        ),
        LearnerQuestion(
            id = "q8",
            sign = RoadSignKind.ONE_WAY,
            question = "What does a blue rectangular sign with an upward white arrow mean?",
            options = listOf("One-way road ahead", "Two-way traffic", "Dead end"),
            correctIndex = 0,
            explanation = "Blue rectangle with upward arrow indicates one-way traffic direction."
        ),
        LearnerQuestion(
            id = "q9",
            sign = RoadSignKind.NARROW_BRIDGE,
            question = "What should you do at a Narrow Bridge warning sign?",
            options = listOf("Overtake quickly", "Slow down and watch oncoming vehicles", "Stop and reverse"),
            correctIndex = 1,
            explanation = "Never overtake on a narrow bridge; slow down and give way."
        ),
        LearnerQuestion(
            id = "q10",
            sign = RoadSignKind.HOSPITAL,
            question = "What does a blue square with a bed and red cross mean?",
            options = listOf("Hotel ahead", "Hospital ahead — do not honk", "Police station"),
            correctIndex = 1,
            explanation = "Hospital zone ahead; drive calmly and avoid unnecessary horn use."
        ),
        LearnerQuestion(
            id = "q11",
            sign = RoadSignKind.NONE,
            question = "When an ambulance with siren approaches from behind, you must:",
            options = listOf("Move aside and give free passage", "Speed up ahead of it", "Stop in the middle"),
            correctIndex = 0,
            explanation = "By law, emergency vehicles must be given immediate clear passage."
        ),
        LearnerQuestion(
            id = "q12",
            sign = RoadSignKind.NONE,
            question = "Which document is mandatory for Learner/DL applicants aged 40 or above?",
            options = listOf("Form 1A Medical Certificate", "Passport only", "Loan sanction letter"),
            correctIndex = 0,
            explanation = "Under Central Motor Vehicles rules, applicants aged 40+ need Form 1A signed by a doctor."
        ),
        LearnerQuestion(
            id = "q13",
            sign = RoadSignKind.NONE,
            question = "Using a hand-held mobile phone while driving is:",
            options = listOf("Allowed at red lights", "Strictly prohibited and punishable", "Allowed under 20 km/h"),
            correctIndex = 1,
            explanation = "Using a hand-held mobile phone while driving is a punishable offense."
        ),
        LearnerQuestion(
            id = "q14",
            sign = RoadSignKind.NONE,
            question = "What does a blinking red traffic light mean?",
            options = listOf("Speed through", "Stop, check both ways, then proceed safely", "Traffic signal broken — ignore"),
            correctIndex = 1,
            explanation = "Treat a flashing red light like a STOP sign: halt and proceed only when clear."
        ),
        LearnerQuestion(
            id = "q15",
            sign = RoadSignKind.NONE,
            question = "Before overtaking another vehicle, you should ensure:",
            options = listOf("The road ahead is clear and safe", "It is a blind curve", "You are on a zebra crossing"),
            correctIndex = 0,
            explanation = "Never overtake on blind curves, hills, intersections, or pedestrian crossings."
        )
    )

    private val hindiQuestions = listOf(
        LearnerQuestion("q1", RoadSignKind.STOP, "लाल अष्टकोण (STOP) चिन्ह का क्या अर्थ है?", listOf("पूरी तरह रुकें", "हॉर्न बजाकर निकलें", "पार्किंग करें"), 0, "STOP चिन्ह पर वाहन को पूरी तरह रोकना अनिवार्य है।"),
        LearnerQuestion("q2", RoadSignKind.NO_ENTRY, "सफेद आड़ी पट्टी वाला लाल गोला क्या दर्शाता है?", listOf("एक तरफ रास्ता", "प्रवेश निषेध (No Entry)", "गति सीमा"), 1, "इस मार्ग में वाहन ले जाना मना है।"),
        LearnerQuestion("q3", RoadSignKind.SPEED_LIMIT_50, "लाल गोले में 50 लिखा होने का मतलब है:", listOf("अधिकतम गति 50 किमी/घंटा", "कम से कम 50 की रफ्तार", "50 किमी दूरी"), 0, "50 किमी/घंटा से तेज गाड़ी न चलाएं।"),
        LearnerQuestion("q4", RoadSignKind.SCHOOL_AHEAD, "त्रिभुज में बच्चों का चिन्ह क्या बताता है?", listOf("आगे स्कूल है — धीरे चलें", "रास्ता बंद है", "पार्किंग क्षेत्र"), 0, "स्कूल क्षेत्र में गति धीमी रखें और बच्चों का ध्यान दें।"),
        LearnerQuestion("q5", RoadSignKind.ZEBRA_CROSSING, "ज़ेबरा क्रॉसिंग पर पहला अधिकार किसका होता है?", listOf("कारों का", "पैदल चलने वालों का", "दोपहिया वाहनों का"), 1, "पैदल यात्री को सड़क पार करने देना अनिवार्य है।"),
        LearnerQuestion("q6", RoadSignKind.U_TURN_PROHIBITED, "लाल गोले में कटे हुए U-तीर का अर्थ है:", listOf("U-टर्न लेना जरूरी", "U-टर्न मना है", "बाएं मुड़ें"), 1, "यहाँ गाड़ी को वापस घुमाना (U-टर्न) मना है।"),
        LearnerQuestion("q7", RoadSignKind.NO_PARKING, "लाल गोले में कटा हुआ 'P' क्या दर्शाता है?", listOf("पार्किंग क्षेत्र", "पेट्रोल पंप", "पार्किंग मना है (No Parking)"), 2, "यहाँ गाड़ी पार्क करना मना है।"),
        LearnerQuestion("q8", RoadSignKind.ONE_WAY, "नीले आयत में ऊपर जाता सफेद तीर बताता है:", listOf("एकतरफा मार्ग (One Way)", "दोनों तरफ यातायात", "आगे रास्ता बंद"), 0, "यह केवल एक दिशा का मार्ग है।"),
        LearnerQuestion("q9", RoadSignKind.NARROW_BRIDGE, "संकरा पुल (Narrow Bridge) चिन्ह पर क्या करें?", listOf("तेजी से ओवरटेक करें", "गति धीमी करें और सामने का वाहन देखें", "रुककर पीछे लौटें"), 1, "संकरे पुल पर कभी ओवरटेक न करें।"),
        LearnerQuestion("q10", RoadSignKind.HOSPITAL, "नीले वर्ग में बिस्तर और लाल '+' चिन्ह का अर्थ है:", listOf("होटल", "आगे अस्पताल है — हॉर्न न बजाएं", "पुलिस थाना"), 1, "अस्पताल के पास बिना वजह हॉर्न न बजाएं।"),
        LearnerQuestion("q11", RoadSignKind.NONE, "पीछे से सायरन बजाती एम्बुलेंस आने पर आपको:", listOf("किनारे हटकर तुरंत रास्ता देना चाहिए", "और तेज चलना चाहिए", "बीच सड़क रुकना चाहिए"), 0, "आपातकालीन वाहन को तुरंत रास्ता देना कानूनी नियम है।"),
        LearnerQuestion("q12", RoadSignKind.NONE, "40 वर्ष या अधिक उम्र के आवेदक के लिए कौन सा फॉर्म अनिवार्य है?", listOf("फॉर्म 1A मेडिकल प्रमाणपत्र", "केवल पासपोर्ट", "लोन पत्र"), 0, "40+ उम्र में डॉक्टर द्वारा हस्ताक्षरित फॉर्म 1A जरूरी है।"),
        LearnerQuestion("q13", RoadSignKind.NONE, "गाड़ी चलाते समय हाथ में मोबाइल फोन इस्तेमाल करना:", listOf("लाल बत्ती पर ठीक है", "सख्त मना और दंडनीय अपराध है", "धीरे चलने पर ठीक है"), 1, "ड्राइविंग के दौरान हाथ में फोन इस्तेमाल करना दंडनीय है।"),
        LearnerQuestion("q14", RoadSignKind.NONE, "चमकती लाल ट्रैफिक बत्ती का मतलब क्या है?", listOf("तेज निकलें", "रुकें, दोनों ओर देखें और सुरक्षित होने पर बढ़ें", "नियम नहीं लागू"), 1, "ब्लिंकिंग रेड लाइट पर रुककर रास्ता जांचने के बाद ही आगे बढ़ें।"),
        LearnerQuestion("q15", RoadSignKind.NONE, "किसी वाहन को ओवरटेक करने से पहले क्या जांचना जरूरी है?", listOf("आगे का रास्ता साफ और सुरक्षित हो", "अंधा मोड़ हो", "ज़ेबरा क्रॉसिंग हो"), 0, "अंधे मोड़, चौराहे या ज़ेबरा क्रॉसिंग पर कभी ओवरटेक न करें।")
    )

    private val teluguQuestions = listOf(
        LearnerQuestion("q1", RoadSignKind.STOP, "ఎరుపు అష్టభుజి (STOP) గుర్తు అర్థం ఏమిటి?", listOf("పూర్తిగా ఆగాలి", "హారన్ కొట్టి వెళ్ళాలి", "పార్కింగ్ అనుమతి"), 0, "STOP గుర్తు వద్ద వాహనాన్ని పూర్తిగా ఆపడం తప్పనిసరి."),
        LearnerQuestion("q2", RoadSignKind.NO_ENTRY, "తెలుపు అడ్డుగీత ఉన్న ఎరుపు వృత్తం అర్థం ఏమిటి?", listOf("ఒక వైపు దారి", "ప్రవేశం నిషేధం (No Entry)", "వేగ పరిమితి"), 1, "ఈ మార్గంలో వాహనాలు ప్రవేశించకూడదు."),
        LearnerQuestion("q3", RoadSignKind.SPEED_LIMIT_50, "ఎరుపు వృత్తంలో 50 అని ఉంటే దాని అర్థం:", listOf("గరిష్ట వేగం గంటకు 50 కి.మీ", "కనీస వేగం 50", "50 కి.మీ దూరం"), 0, "గంటకు 50 కి.మీ కంటే వేగంగా నడపకూడదు."),
        LearnerQuestion("q4", RoadSignKind.SCHOOL_AHEAD, "త్రిభుజంలో పిల్లల గుర్తు ఏమి సూచిస్తుంది?", listOf("ముందు పాఠశాల ఉంది — నెమ్మదిగా వెళ్ళండి", "దారి మూసివేత", "పార్కింగ్ జోన్"), 0, "పాఠశాల ప్రాంతంలో వేగం తగ్గించి జాగ్రత్తగా నడపండి."),
        LearnerQuestion("q5", RoadSignKind.ZEBRA_CROSSING, "జీబ్రా క్రాసింగ్ వద్ద ఎవరికి మొదటి ప్రాధాన్యత?", listOf("కార్లకు", "నడిచి వెళ్ళే పాదచారులకు", "బైకులకు"), 1, "పాదచారులు రోడ్డు దాటే వరకు వాహనాలు ఆపాలి."),
        LearnerQuestion("q6", RoadSignKind.U_TURN_PROHIBITED, "ఎరుపు వృత్తంలో కొట్టేసిన U-బాణం అర్థం:", listOf("U-టర్న్ తప్పనిసరి", "U-టర్న్ నిషేధం", "ఎడమవైపు తిరగండి"), 1, "ఇక్కడ వాహనాన్ని వెనక్కి తిప్పడం (U-Turn) నిషేధం."),
        LearnerQuestion("q7", RoadSignKind.NO_PARKING, "ఎరుపు వృత్తంలో కొట్టేసిన 'P' అక్షరం అర్థం:", listOf("పార్కింగ్ జోన్", "పెట్రోల్ బంక్", "నో పార్కింగ్"), 2, "ఇక్కడ వాహనం పార్క్ చేయకూడదు."),
        LearnerQuestion("q8", RoadSignKind.ONE_WAY, "నీలం దీర్ఘచతురస్రంలో పైకి ఉన్న తెలుపు బాణం అర్థం:", listOf("వన్‌-వే రోడ్డు", "రెండు వైపుల ట్రాఫిక్", "దారి లేదు"), 0, "ఇది ఒకే దిశలో వెళ్ళే వన్‌-వే రహదారి."),
        LearnerQuestion("q9", RoadSignKind.NARROW_BRIDGE, "ఇరుకైన వంతెన గుర్తు కనిపిస్తే ఏమి చేయాలి?", listOf("వేగంగా ఓవర్‌టేక్ చేయాలి", "వేగం తగ్గించి ఎదుటి వాహనాలను గమనించాలి", "వెనక్కి వెళ్ళాలి"), 1, "ఇరుకైన వంతెనపై ఎప్పుడూ ఓవర్‌టేక్ చేయవద్దు."),
        LearnerQuestion("q10", RoadSignKind.HOSPITAL, "నీలం చతురస్రంలో మంచం & ఎరుపు '+' గుర్తు అర్థం:", listOf("హోటల్", "ముందు ఆసుపత్రి ఉంది — హారన్ కొట్టవద్దు", "పోలీస్ స్టేషన్"), 1, "ఆసుపత్రి వద్ద అనవసరంగా హారన్ కొట్టకూడదు."),
        LearnerQuestion("q11", RoadSignKind.NONE, "వెనక నుండి సైరన్‌తో అంబులెన్స్ వస్తుంటే మీరు:", listOf("పక్కకు జరిగి వెంటనే దారి ఇవ్వాలి", "వేగం పెంచాలి", "మధ్యలో ఆపాలి"), 0, "అత్యవసర వాహనాలకు వెంటనే దారి ఇవ్వడం చట్టం."),
        LearnerQuestion("q12", RoadSignKind.NONE, "40 ఏళ్లు లేదా అంతకంటే ఎక్కువ వయసు దరఖాస్తుదారులకు తప్పనిసరి ఫారం:", listOf("ఫారం 1A మెడికల్ సర్టిఫికేట్", "పాస్‌పోర్ట్ మాత్రమే", "లోన్ పత్రం"), 0, "40+ వయస్సు వారికి డాక్టర్ సంతకం చేసిన ఫారం 1A తప్పనిసరి."),
        LearnerQuestion("q13", RoadSignKind.NONE, "డ్రైవింగ్ చేస్తూ చేతిలో మొబైల్ ఫోన్ మాట్లాడటం:", listOf("రెడ్ లైట్ వద్ద ఓకే", "పూర్తిగా నిషేధం & శిక్షార్హమైన నేరం", "నెమ్మదిగా వెళితే ఓకే"), 1, "డ్రైవింగ్ చేస్తూ చేతిలో ఫోన్ వాడటం నేరం."),
        LearnerQuestion("q14", RoadSignKind.NONE, "మిణుకుమిణుకుమనే ఎరుపు సిగ్నల్ అర్థం ఏమిటి?", listOf("వేగంగా వెళ్ళండి", "ఆగి, రెండు వైపులా చూసి సురక్షితంగా ముందుకు వెళ్ళండి", "పట్టించుకోవద్దు"), 1, "ఫ్లాషింగ్ రెడ్ లైట్ వద్ద పూర్తిగా ఆగి దారి చూసి వెళ్ళాలి."),
        LearnerQuestion("q15", RoadSignKind.NONE, "మరో వాహనాన్ని ఓవర్‌టేక్ చేసే ముందు ఏమి చూడాలి?", listOf("ముందు దారి స్పష్టంగా మరియు సురక్షితంగా ఉందని నిర్ధారించుకోవాలి", "మలుపు వద్ద ఉండాలి", "జీబ్రా క్రాసింగ్‌పై ఉండాలి"), 0, "మలుపులు, కూడళ్లు, జీబ్రా క్రాసింగ్ వద్ద ఓవర్‌టేక్ చేయవద్దు.")
    )
}
