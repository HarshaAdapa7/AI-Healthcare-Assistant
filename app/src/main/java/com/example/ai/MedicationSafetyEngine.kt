package com.example.ai

import com.example.data.entity.MedicationEntity
import com.example.data.model.AppLanguage

enum class SafetySeverity {
    CRITICAL,
    HIGH,
    MODERATE,
    INFO
}

data class MedicationSafetyAlert(
    val id: String,
    val severity: SafetySeverity,
    val title: String,
    val summary: String,
    val involvedItems: List<String>,
    val recommendation: String
)

/**
 * Deterministic, offline-first Medication Safety Shield.
 * Flags allergy cross-reactivity, duplicate active ingredients, drug-drug interactions,
 * and absorption-sensitive timing conflicts without diagnosing or altering prescriptions.
 */
object MedicationSafetyEngine {

    private data class InteractionRule(
        val id: String,
        val ingredientA: List<String>,
        val ingredientB: List<String>,
        val severity: SafetySeverity,
        val titleEn: String,
        val titleTe: String,
        val titleHi: String,
        val detailEn: String,
        val detailTe: String,
        val detailHi: String,
        val adviceEn: String,
        val adviceTe: String,
        val adviceHi: String
    )

    private val ingredientAliases: Map<String, List<String>> = mapOf(
        "paracetamol" to listOf("paracetamol", "acetaminophen", "dolo", "dollo", "crocin", "calpol", "pacimol"),
        "aspirin" to listOf("aspirin", "ecosprin", "disprin"),
        "ibuprofen" to listOf("ibuprofen", "brufen", "combiflam"),
        "diclofenac" to listOf("diclofenac", "voveran"),
        "warfarin" to listOf("warfarin", "acitrom"),
        "amoxicillin" to listOf("amoxicillin", "augmentin", "mox", "penicillin", "ampicillin"),
        "metformin" to listOf("metformin", "glycomet", "glucophage"),
        "telmisartan" to listOf("telmisartan", "telma"),
        "losartan" to listOf("losartan", "losar", "repac"),
        "amlodipine" to listOf("amlodipine", "amlokind", "stamlo"),
        "levothyroxine" to listOf("thyronorm", "levothyroxine", "eltroxin", "thyroxine"),
        "ppi" to listOf("pantoprazole", "omeprazole", "pan d", "pan-d", "rabeprazole", "esomeprazole"),
        "ciprofloxacin" to listOf("ciprofloxacin", "ciplox"),
        "azithromycin" to listOf("azithromycin", "azee"),
        "atorvastatin" to listOf("atorvastatin", "atorva", "lipitor"),
        "insulin" to listOf("insulin", "glargine", "novorapid", "mixtard")
    )

    private val interactionRules = listOf(
        InteractionRule(
            id = "bleeding_aspirin_nsaid",
            ingredientA = listOf("aspirin"),
            ingredientB = listOf("ibuprofen", "diclofenac"),
            severity = SafetySeverity.HIGH,
            titleEn = "Bleeding Risk & Reduced Heart Protection",
            titleTe = "రక్తస్రావం ప్రమాదం & గుండె రక్షణ తగ్గుదల",
            titleHi = "रक्तस्राव का जोखिम और हृदय सुरक्षा में कमी",
            detailEn = "Combining aspirin with NSAIDs (ibuprofen/diclofenac) increases stomach bleeding risk and can blunt aspirin's cardioprotective effect.",
            detailTe = "ఆస్పిరిన్‌తో ఐబుప్రోఫెన్ లేదా డైక్లోఫెనాక్ కలపడం వల్ల కడుపులో రక్తస్రావం ప్రమాదం పెరుగుతుంది.",
            detailHi = "एस्पिरिन के साथ इबुप्रोफेन/डाइक्लोफेनाक लेने से पेट में रक्तस्राव का खतरा बढ़ सकता है।",
            adviceEn = "Confirm safe pain-relief alternatives with your doctor or pharmacist.",
            adviceTe = "సురక్షితమైన నొప్పి నివారణ కోసం మీ వైద్యుడిని సంప్రదించండి.",
            adviceHi = "सुरक्षित विकल्प के लिए अपने डॉक्टर या फार्मासिस्ट से सलाह लें।"
        ),
        InteractionRule(
            id = "bleeding_warfarin_nsaid",
            ingredientA = listOf("warfarin"),
            ingredientB = listOf("aspirin", "ibuprofen", "diclofenac"),
            severity = SafetySeverity.CRITICAL,
            titleEn = "Severe Bleeding Interaction",
            titleTe = "తీవ్రమైన రక్తస్రావం హెచ్చరిక",
            titleHi = "गंभीर रक्तस्राव परस्पर क्रिया",
            detailEn = "Blood thinners (warfarin) combined with aspirin or NSAIDs substantially increase serious bleeding risk.",
            detailTe = "రక్తాన్ని పలుచన చేసే మందులతో ఆస్పిరిన్/NSAID తీసుకోవడం వల్ల తీవ్ర రక్తస్రావ ప్రమాదం ఉంటుంది.",
            detailHi = "खून पतला करने वाली दवा के साथ एस्पिरिन/NSAID लेने से गंभीर रक्तस्राव का खतरा काफी बढ़ जाता है।",
            adviceEn = "Do not combine without explicit physician supervision. Contact your prescribing doctor.",
            adviceTe = "వైద్యుడి పర్యవేక్షణ లేకుండా కలిపి తీసుకోవద్దు.",
            adviceHi = "डॉक्टर की सलाह के बिना इन दवाओं को एक साथ न लें।"
        ),
        InteractionRule(
            id = "duplicate_arb",
            ingredientA = listOf("telmisartan"),
            ingredientB = listOf("losartan"),
            severity = SafetySeverity.HIGH,
            titleEn = "Duplicate Blood-Pressure Class (ARB)",
            titleTe = "ఒకే రకమైన బీపీ మందుల పునరావృతం",
            titleHi = "समान रक्तचाप दवा वर्ग (ARB) का दोहराव",
            detailEn = "Telmisartan and Losartan belong to the same ARB class; taking both can cause low BP, high potassium, or kidney strain.",
            detailTe = "టెల్మిసార్టన్ మరియు లోసార్టన్ ఒకే వర్గానికి చెందినవి; కలిపి తీసుకుంటే బీపీ తగ్గే ప్రమాదం ఉంటుంది.",
            detailHi = "टेलमिसार्टन और लोसार्टन एक ही वर्ग की दवाएं हैं; दोनों लेने से बीपी गिर सकता है या किडनी पर असर पड़ सकता है।",
            adviceEn = "Verify with your doctor whether one replaces the other.",
            adviceTe = "ఒకదాని బదులు మరొకటి సూచించారో లేదో డాక్టర్‌ని నిర్ధారించుకోండి.",
            adviceHi = "डॉक्टर से पुष्टि करें कि क्या एक दवा दूसरी का विकल्प है।"
        ),
        InteractionRule(
            id = "thyroid_ppi_spacing",
            ingredientA = listOf("levothyroxine"),
            ingredientB = listOf("ppi"),
            severity = SafetySeverity.MODERATE,
            titleEn = "Thyroid Absorption Spacing Needed",
            titleTe = "థైరాయిడ్ మందు శోషణ సమయ వ్యత్యాసం",
            titleHi = "थायरॉइड दवा के अवशोषण हेतु अंतराल आवश्यक",
            detailEn = "Acid reducers (pantoprazole/omeprazole) can lower levothyroxine absorption when taken simultaneously.",
            detailTe = "పాంటోప్రజోల్/ఒమేప్రజోల్‌తో కలిపి తీసుకుంటే థైరాయిడ్ మందు పనితీరు తగ్గే అవకాశం ఉంది.",
            detailHi = "पैंटोप्राज़ोल/ओमेप्राज़ोल के साथ लेने पर थायरॉइड दवा का असर कम हो सकता है।",
            adviceEn = "Ask your doctor about separating doses (commonly levothyroxine 30–60 min before breakfast, acid reducer spaced apart).",
            adviceTe = "రెండు మందుల మధ్య సమయ వ్యత్యాసం గురించి డాక్టర్‌ని అడగండి.",
            adviceHi = "दोनों दवाओं के बीच उचित समय अंतराल के बारे में डॉक्टर से पूछें।"
        ),
        InteractionRule(
            id = "hypoglycemia_insulin_check",
            ingredientA = listOf("insulin"),
            ingredientB = listOf("ciprofloxacin"),
            severity = SafetySeverity.MODERATE,
            titleEn = "Blood Sugar Fluctuation Alert",
            titleTe = "రక్తంలో చక్కెర మార్పుల హెచ్చరిక",
            titleHi = "ब्लड शुगर में उतार-चढ़ाव चेतावनी",
            detailEn = "Fluoroquinolone antibiotics like ciprofloxacin can cause unexpected low or high blood sugar in patients using insulin.",
            detailTe = "ఇన్సులిన్ వాడేవారిలో సిప్రోఫ్లోక్సాసిన్ చక్కెర స్థాయిలలో హెచ్చుతగ్గులకు కారణం కావచ్చు.",
            detailHi = "इंसुलिन लेने वाले रोगियों में सिप्रोफ्लोक्सासिन शुगर को अचानक कम या ज्यादा कर सकती है।",
            adviceEn = "Monitor blood glucose more closely and inform your doctor.",
            adviceTe = "బ్లడ్ షుగర్‌ను తరచుగా పరీక్షించుకుని డాక్టర్‌కు తెలియజేయండి.",
            adviceHi = "ब्लड शुगर की नियमित जांच करें और डॉक्टर को सूचित करें।"
        )
    )

    fun analyzeActiveMedications(
        medications: List<MedicationEntity>,
        knownAllergies: List<String>,
        language: AppLanguage = AppLanguage.ENGLISH
    ): List<MedicationSafetyAlert> {
        val active = medications.filter { it.isActive }
        if (active.isEmpty()) return emptyList()

        val alerts = mutableListOf<MedicationSafetyAlert>()
        val normalizedMeds = active.map { it to detectCanonicalIngredients(it.medicineName) }
        val allergyText = knownAllergies.joinToString(" ").lowercase()

        // 1. Allergy cross-reactivity (e.g., Penicillin allergy vs Amoxicillin/Augmentin)
        if (allergyText.contains("penicillin")) {
            val conflicting = normalizedMeds.filter { (_, ings) -> "amoxicillin" in ings }
            if (conflicting.isNotEmpty()) {
                val names = conflicting.map { it.first.medicineName }.distinct()
                alerts.add(
                    MedicationSafetyAlert(
                        id = "allergy_penicillin",
                        severity = SafetySeverity.CRITICAL,
                        title = when (language) {
                            AppLanguage.TELUGU -> "పెన్సిలిన్ అలెర్జీ హెచ్చరిక"
                            AppLanguage.HINDI -> "पेनिसिलिन एलर्जी चेतावनी"
                            AppLanguage.ENGLISH -> "Penicillin Allergy Conflict"
                        },
                        summary = when (language) {
                            AppLanguage.TELUGU -> "మీ ప్రొఫైల్‌లో పెన్సిలిన్ అలెర్జీ నమోదైంది. ${names.joinToString(", ")} ఈ వర్గానికి చెందిన యాంటీబయాటిక్."
                            AppLanguage.HINDI -> "आपकी प्रोफ़ाइल में पेनिसिलिन एलर्जी दर्ज है। ${names.joinToString(", ")} उसी परिवार की एंटीबायोटिक है।"
                            AppLanguage.ENGLISH -> "Your profile lists a Penicillin allergy, and ${names.joinToString(", ")} belongs to the penicillin-class antibiotics."
                        },
                        involvedItems = names,
                        recommendation = when (language) {
                            AppLanguage.TELUGU -> "తక్షణమే ఈ మందును సూచించిన వైద్యుడిని సంప్రదించండి. అత్యవసర అలెర్జీ లక్షణాలు ఉంటే 108 కు కాల్ చేయండి."
                            AppLanguage.HINDI -> "तुरंत अपने डॉक्टर से संपर्क करें। गंभीर एलर्जी लक्षण दिखने पर 108 पर कॉल करें।"
                            AppLanguage.ENGLISH -> "Verify immediately with your prescribing doctor before taking a dose. Call 108 for swelling or breathing trouble."
                        }
                    )
                )
            }
        }

        // 2. Duplicate active ingredient detection (e.g., Dolo 650 + Paracetamol / Combiflam)
        val ingredientToMeds = mutableMapOf<String, MutableList<MedicationEntity>>()
        for ((med, ings) in normalizedMeds) {
            for (ing in ings) {
                ingredientToMeds.getOrPut(ing) { mutableListOf() }.add(med)
            }
        }
        for ((ing, medsWithIng) in ingredientToMeds) {
            val distinctNames = medsWithIng.map { it.medicineName.trim() }.distinct()
            if (medsWithIng.size >= 2 && (distinctNames.size >= 2 || ing == "paracetamol")) {
                alerts.add(
                    MedicationSafetyAlert(
                        id = "duplicate_$ing",
                        severity = if (ing == "paracetamol") SafetySeverity.HIGH else SafetySeverity.MODERATE,
                        title = when (language) {
                            AppLanguage.TELUGU -> "పునరావృత మందు పదార్థం: ${ing.replaceFirstChar { it.uppercase() }}"
                            AppLanguage.HINDI -> "समान दवा तत्व का दोहराव: ${ing.replaceFirstChar { it.uppercase() }}"
                            AppLanguage.ENGLISH -> "Duplicate Ingredient: ${ing.replaceFirstChar { it.uppercase() }}"
                        },
                        summary = when (language) {
                            AppLanguage.TELUGU -> "${distinctNames.joinToString(", ")} లో ఒకే పదార్థం ($ing) ఉండవచ్చు. అధిక మోతాదు ప్రమాదం."
                            AppLanguage.HINDI -> "${distinctNames.joinToString(", ")} में एक ही तत्व ($ing) हो सकता है, जिससे ओवरडोज़ का खतरा बढ़ता है।"
                            AppLanguage.ENGLISH -> "Multiple active entries (${distinctNames.joinToString(", ")}) may contain $ing, increasing accidental double-dosing risk."
                        },
                        involvedItems = distinctNames,
                        recommendation = when (language) {
                            AppLanguage.TELUGU -> "దయచేసి వైద్యుడు లేదా ఫార్మసిస్ట్‌తో మోతాదును సరిచూసుకోండి."
                            AppLanguage.HINDI -> "कृपया डॉक्टर या फार्मासिस्ट से अपनी कुल दैनिक खुराक की पुष्टि करें।"
                            AppLanguage.ENGLISH -> "Check total daily dose with your doctor or pharmacist before taking both."
                        }
                    )
                )
            }
        }

        // 3. Drug-drug interaction & timing rules
        val presentIngredients = ingredientToMeds.keys
        for (rule in interactionRules) {
            val matchA = rule.ingredientA.filter { it in presentIngredients }
            val matchB = rule.ingredientB.filter { it in presentIngredients }
            if (matchA.isNotEmpty() && matchB.isNotEmpty()) {
                val items = (matchA + matchB)
                    .flatMap { ingredientToMeds[it].orEmpty() }
                    .map { it.medicineName }
                    .distinct()
                alerts.add(
                    MedicationSafetyAlert(
                        id = rule.id,
                        severity = rule.severity,
                        title = when (language) {
                            AppLanguage.TELUGU -> rule.titleTe
                            AppLanguage.HINDI -> rule.titleHi
                            AppLanguage.ENGLISH -> rule.titleEn
                        },
                        summary = when (language) {
                            AppLanguage.TELUGU -> rule.detailTe
                            AppLanguage.HINDI -> rule.detailHi
                            AppLanguage.ENGLISH -> rule.detailEn
                        },
                        involvedItems = items,
                        recommendation = when (language) {
                            AppLanguage.TELUGU -> rule.adviceTe
                            AppLanguage.HINDI -> rule.adviceHi
                            AppLanguage.ENGLISH -> rule.adviceEn
                        }
                    )
                )
            }
        }

        return alerts.sortedBy { it.severity.ordinal }
    }

    fun detectCanonicalIngredients(medicineName: String): Set<String> {
        val lower = medicineName.lowercase()
        val found = mutableSetOf<String>()
        for ((canonical, aliases) in ingredientAliases) {
            if (aliases.any { lower.contains(it) }) {
                found.add(canonical)
            }
        }
        // Combiflam also contains paracetamol
        if (lower.contains("combiflam")) {
            found.add("paracetamol")
        }
        return found
    }
}
