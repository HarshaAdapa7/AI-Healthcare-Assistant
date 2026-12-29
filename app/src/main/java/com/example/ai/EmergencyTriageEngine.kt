package com.example.ai

import com.example.data.model.AppLanguage

enum class TriageLevel {
    CRITICAL_CALL_108,
    URGENT_ER_NOW,
    SEE_DOCTOR_24H,
    SELF_CARE_FIRST_AID
}

data class TriageAssessment(
    val level: TriageLevel,
    val title: String,
    val matchedRedFlags: List<String>,
    val immediateActions: List<String>,
    val recommendedCare: String,
    val shouldShowSosActions: Boolean
)

/**
 * Non-diagnostic WHO/ICMR-aligned red-flag triage classifier.
 * Assesses urgency only — never diagnoses illnesses or prescribes drugs.
 */
object EmergencyTriageEngine {

    fun assess(query: String, language: AppLanguage): TriageAssessment? {
        val lower = query.lowercase().trim()
        if (lower.isBlank()) return null

        val flags = mutableListOf<String>()

        // Critical 108 triggers
        val chestPain = containsAny(lower, "chest pain", "chest tightness", "heart attack", "గుండె నొప్పి", "ఛాతీ నొప్పి", "గుండెపోటు", "सीने में दर्द", "हार्ट अटैक")
        val breathing = containsAny(lower, "shortness of breath", "difficulty breathing", "can't breathe", "breathless", "gasping", "శ్వాస తీసుకోవడంలో ఇబ్బంది", "ఊపిరి ఆడటం లేదు", "सांस लेने में तकलीफ", "दम घुट")
        val stroke = containsAny(lower, "slurred speech", "face droop", "facial droop", "one side weak", "arm weakness", "stroke", "పక్షవాతం", "మాట తడబడటం", "लकवा", "चेहरा टेढ़ा")
        val unconscious = containsAny(lower, "unconscious", "not waking", "fainted", "collapsed", "seizure", "fits", "convulsion", "స్పృహ కోల్పో", "ఫిట్స్", "మూర్ఛ", "बेहोश", "दौरा")
        val severeBleeding = containsAny(lower, "severe bleeding", "heavy bleeding", "won't stop bleeding", "vomiting blood", "రక్తస్రావం", "खून बह", "रक्तस्राव")
        val snakeOrPoison = containsAny(lower, "snake bite", "snakebite", "poison", "swallowed poison", "overdose", "పాము కాటు", "విషం", "सांप काटना", "सांप ने काटा", "जहर")
        val anaphylaxis = containsAny(lower, "throat swelling", "lip swelling", "allergic reaction", "anaphylaxis", "గొంతు వాపు", "गले में सूजन", "एलर्जी")

        if (chestPain) flags.add("Chest Pain / Tightness")
        if (breathing) flags.add("Breathing Difficulty")
        if (stroke) flags.add("Possible Stroke Sign (FAST)")
        if (unconscious) flags.add("Unresponsive / Seizure")
        if (severeBleeding) flags.add("Severe Bleeding")
        if (snakeOrPoison) flags.add("Snake Bite / Poisoning")
        if (anaphylaxis) flags.add("Severe Allergic Reaction")

        if (flags.isNotEmpty()) {
            return TriageAssessment(
                level = TriageLevel.CRITICAL_CALL_108,
                title = when (language) {
                    AppLanguage.TELUGU -> "🚨 అత్యవసరం: వెంటనే 108 కు కాల్ చేయండి"
                    AppLanguage.HINDI -> "🚨 आपातकाल: तुरंत 108 पर कॉल करें"
                    AppLanguage.ENGLISH -> "🚨 CRITICAL: Call 108 Immediately"
                },
                matchedRedFlags = flags,
                immediateActions = when (language) {
                    AppLanguage.TELUGU -> listOf(
                        "ఆలస్యం చేయకుండా 108 (అంబులెన్స్) లేదా 112 కు కాల్ చేయండి.",
                        "బాధితుడిని ప్రశాంతంగా ఉంచి, సురక్షితంగా కూర్చోబెట్టండి లేదా పడుకోబెట్టండి.",
                        "డ్రైవ్ చేయనివ్వవద్దు; మీ లైవ్ జీపీఎస్ SOS SMS కుటుంబానికి పంపండి."
                    )
                    AppLanguage.HINDI -> listOf(
                        "बिना देर किए 108 (एम्बुलेंस) या 112 पर कॉल करें।",
                        "रोगी को शांत रखें और सुरक्षित स्थिति में बैठाएं या लिटाएं।",
                        "खुद गाड़ी न चलाने दें; परिवार को लाइव जीपीएस SOS संदेश भेजें।"
                    )
                    AppLanguage.ENGLISH -> listOf(
                        "Dial 108 (Ambulance) or 112 immediately — do not wait for symptoms to pass.",
                        "Keep the person calm, seated or lying safely, and do not let them drive.",
                        "Send a live GPS SOS alert to your emergency contact now."
                    )
                },
                recommendedCare = "24/7 Emergency / Trauma Center",
                shouldShowSosActions = true
            )
        }

        // Urgent ER triggers
        val highFeverStiffNeck = containsAny(lower, "stiff neck", "very high fever", "104 fever", "103 fever", "మెడ బిగువు", "గట్టి జ్వరం", "गर्दन अकड़", "तेज बुखार")
        val severeBurnOrFracture = containsAny(lower, "severe burn", "fracture", "broken bone", "head injury", "ఎముక విరిగి", "తల గాయం", "गंभीर जलन", "हड्डी टूट", "सिर में चोट")
        val persistentVomiting = containsAny(lower, "severe dehydration", "cannot keep water", "blood in urine", "blood in stool", "తీవ్రమైన నొప్పి", "गंभीर दर्द")

        if (highFeverStiffNeck) flags.add("High Fever / Stiff Neck")
        if (severeBurnOrFracture) flags.add("Major Burn / Trauma / Fracture")
        if (persistentVomiting) flags.add("Severe Pain / Dehydration")

        if (flags.isNotEmpty()) {
            return TriageAssessment(
                level = TriageLevel.URGENT_ER_NOW,
                title = when (language) {
                    AppLanguage.TELUGU -> "⚠️ తక్షణ వైద్య సంరక్షణ అవసరం"
                    AppLanguage.HINDI -> "⚠️ तत्काल आपातकालीन देखभाल लें"
                    AppLanguage.ENGLISH -> "⚠️ URGENT: Visit Emergency Care Now"
                },
                matchedRedFlags = flags,
                immediateActions = when (language) {
                    AppLanguage.TELUGU -> listOf(
                        "సమీప 24/7 అత్యవసర ఆసుపత్రికి వెళ్లండి.",
                        "మీ ప్రస్తుత మందులు మరియు అలెర్జీల జాబితాను వెంట తీసుకెళ్లండి."
                    )
                    AppLanguage.HINDI -> listOf(
                        "निकटतम 24/7 आपातकालीन अस्पताल जाएं।",
                        "अपनी वर्तमान दवाओं और एलर्जी की सूची साथ रखें।"
                    )
                    AppLanguage.ENGLISH -> listOf(
                        "Proceed to the nearest 24/7 Emergency Hospital for in-person evaluation.",
                        "Bring your AarogyaSathi Visit Brief (medications, allergies & recent labs)."
                    )
                },
                recommendedCare = "Nearest Emergency Department",
                shouldShowSosActions = true
            )
        }

        // See doctor within 24h
        val feverColdModerate = containsAny(lower, "fever", "persistent cough", "dizziness", "rash", "ear pain", "vomiting", "diarrhea", "జ్వరం", "దగ్గు", "వాంతులు", "बुखार", "खांसी", "चक्कर")
        if (feverColdModerate) {
            return TriageAssessment(
                level = TriageLevel.SEE_DOCTOR_24H,
                title = when (language) {
                    AppLanguage.TELUGU -> "🩺 24 గంటల్లో వైద్యుడిని సంప్రదించండి"
                    AppLanguage.HINDI -> "🩺 24 घंटे के भीतर डॉक्टर से मिलें"
                    AppLanguage.ENGLISH -> "🩺 Non-Urgent: Consult a Doctor (24h)"
                },
                matchedRedFlags = listOf("Moderate Symptom — In-Person Review Advised"),
                immediateActions = when (language) {
                    AppLanguage.TELUGU -> listOf(
                        "తగినంత నీరు త్రాగి విశ్రాంతి తీసుకోండి; వైద్యుడి సలహా లేకుండా యాంటీబయాటిక్స్ వేసుకోవద్దు.",
                        "లక్షణాలు తీవ్రమైతే వెంటనే 108 కు కాల్ చేయండి."
                    )
                    AppLanguage.HINDI -> listOf(
                        "पर्याप्त पानी पिएं और आराम करें; बिना डॉक्टर की सलाह के एंटीबायोटिक न लें।",
                        "लक्षण बढ़ने पर तुरंत 108 पर कॉल करें।"
                    )
                    AppLanguage.ENGLISH -> listOf(
                        "Stay hydrated, rest, and avoid self-starting antibiotics without a prescription.",
                        "Seek urgent care immediately if breathing trouble, confusion, or severe pain develops."
                    )
                },
                recommendedCare = "General Physician / Primary Health Center",
                shouldShowSosActions = false
            )
        }

        // Mild first-aid guidance
        val minorFirstAid = containsAny(lower, "minor burn", "small cut", "scratch", "sprain", "nosebleed", "minor wound", "చిన్న గాయం", "मामूली कट")
        if (minorFirstAid) {
            return TriageAssessment(
                level = TriageLevel.SELF_CARE_FIRST_AID,
                title = when (language) {
                    AppLanguage.TELUGU -> "🩹 ప్రాథమిక ప్రథమ చికిత్స సూచనలు"
                    AppLanguage.HINDI -> "🩹 प्राथमिक उपचार मार्गदर्शन"
                    AppLanguage.ENGLISH -> "🩹 Mild First-Aid Guidance"
                },
                matchedRedFlags = emptyList(),
                immediateActions = when (language) {
                    AppLanguage.TELUGU -> listOf(
                        "గాయాన్ని శుభ్రమైన చల్లటి నీటితో కడిగి, శుభ్రమైన వస్త్రంతో కప్పండి.",
                        "వాపు, చీము లేదా తీవ్రమైన నొప్పి పెరిగితే వైద్యుడిని సంప్రదించండి."
                    )
                    AppLanguage.HINDI -> listOf(
                        "घाव को साफ ठंडे पानी से धोएं और साफ पट्टी से ढकें।",
                        "सूजन, मवाद या तेज दर्द होने पर डॉक्टर से मिलें।"
                    )
                    AppLanguage.ENGLISH -> listOf(
                        "Clean gently with cool running water and cover with a sterile dressing.",
                        "Monitor for redness, swelling, or worsening pain and consult a clinician if unsure."
                    )
                },
                recommendedCare = "Home First Aid (See Doctor if Worsening)",
                shouldShowSosActions = false
            )
        }

        return null
    }

    private fun containsAny(text: String, vararg terms: String): Boolean {
        return terms.any { text.contains(it) }
    }
}
