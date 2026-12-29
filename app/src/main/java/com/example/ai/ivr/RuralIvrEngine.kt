package com.example.ai.ivr

import com.example.ai.EmergencyTriageEngine
import com.example.data.model.AppLanguage
import com.example.data.model.Hospital
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val RURAL_IVR_DEMO_NUMBER = "1800-108-7284"

enum class IvrMenuState {
    IDLE,
    MAIN_MENU,
    BOOK_SPECIALTY,
    BOOK_SLOT,
    BOOK_CONFIRMED,
    MED_REMINDER_MENU,
    HOSPITAL_RESULT,
    EMERGENCY_HOLD,
    APPOINTMENTS_INFO,
    ENDED
}

enum class IvrSpeaker {
    AI_IVR,
    CALLER_DTMF,
    CALLER_VOICE,
    SYSTEM
}

data class IvrTranscriptLine(
    val id: Long,
    val speaker: IvrSpeaker,
    val text: String,
    val keyPressed: String? = null
)

data class IvrContextSnapshot(
    val language: AppLanguage,
    val hospitals: List<Hospital> = emptyList(),
    val activeMedicationCount: Int = 0,
    val activeMedicationNames: List<String> = emptyList(),
    val upcomingAppointmentCount: Int = 0,
    val nextAppointmentSummary: String? = null,
    val patientName: String = "Caller",
    val selectedSpecialty: String = "General Physician",
    val tomorrowDate: String = defaultTomorrowDate()
) {
    val nearestGovernmentHospital: Hospital?
        get() = hospitals.filter { it.isGovernment }.minByOrNull { it.distanceMeters }
            ?: hospitals.filter { it.hasEmergencyCare }.minByOrNull { it.distanceMeters }
            ?: hospitals.minByOrNull { it.distanceMeters }

    val nearestAnyHospital: Hospital?
        get() = hospitals.minByOrNull { it.distanceMeters }
}

sealed class IvrSideEffect {
    data class BookAppointment(
        val doctorName: String,
        val specialty: String,
        val hospitalName: String,
        val phone: String,
        val date: String,
        val time: String,
        val token: String,
        val smsReceipt: String
    ) : IvrSideEffect()

    data class CreateMedicationReminder(
        val medicineName: String,
        val dosage: String,
        val timeString: String,
        val smsReceipt: String
    ) : IvrSideEffect()

    data class CreateCheckupReminder(
        val checkupType: String,
        val date: String,
        val timeString: String,
        val hospitalName: String,
        val smsReceipt: String
    ) : IvrSideEffect()

    data class DialPhone(val phoneNumber: String) : IvrSideEffect()
    data object TriggerSosSms : IvrSideEffect()
    data class SwitchLanguage(val language: AppLanguage) : IvrSideEffect()
    data object EndCall : IvrSideEffect()
}

data class IvrTransition(
    val nextState: IvrMenuState,
    val spokenPrompt: String,
    val selectedSpecialty: String = "General Physician",
    val sideEffect: IvrSideEffect? = null,
    val smsReceipt: String? = null,
    val menuHints: List<Pair<String, String>> = emptyList()
)

fun defaultTomorrowDate(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

/**
 * Pure Kotlin DTMF + Voice IVR state machine for AarogyaSathi Gramin IVR (rural keypad phone showcase).
 * Designed for 2G feature phones with zero internet requirement.
 */
object RuralIvrEngine {

    fun generateToken(seed: String): String {
        val hash = kotlin.math.abs(seed.hashCode())
        val num = 1000 + (hash % 9000)
        return "AS-$num"
    }

    fun startCall(ctx: IvrContextSnapshot): IvrTransition {
        return IvrTransition(
            nextState = IvrMenuState.MAIN_MENU,
            spokenPrompt = mainMenuPrompt(ctx.language),
            selectedSpecialty = ctx.selectedSpecialty,
            menuHints = mainMenuHints(ctx.language)
        )
    }

    fun handleKey(
        key: String,
        currentState: IvrMenuState,
        ctx: IvrContextSnapshot
    ): IvrTransition {
        val clean = key.trim()
        val lang = ctx.language

        // Global Hang Up key
        if (clean == "#" && currentState != IvrMenuState.IDLE && currentState != IvrMenuState.ENDED) {
            return IvrTransition(
                nextState = IvrMenuState.ENDED,
                spokenPrompt = when (lang) {
                    AppLanguage.TELUGU -> "ఆరోగ్యసాథి గ్రామీణ AI హెల్ప్‌లైన్‌కు కాల్ చేసినందుకు ధన్యవాదాలు. మీ SMS రసీదు పంపబడింది. జాగ్రత్తగా ఉండండి."
                    AppLanguage.HINDI -> "आरोग्यसाथी ग्रामीण AI हेल्पलाइन पर कॉल करने के लिए धन्यवाद। आपकी SMS रसीद भेज दी गई है। स्वस्थ रहें।"
                    AppLanguage.ENGLISH -> "Thank you for calling AarogyaSathi Rural AI Helpline. Your SMS receipt is ready. Stay safe."
                },
                selectedSpecialty = ctx.selectedSpecialty,
                sideEffect = IvrSideEffect.EndCall
            )
        }

        // Global Language Cycle
        if (clean == "9" && currentState != IvrMenuState.IDLE && currentState != IvrMenuState.ENDED) {
            val nextLang = when (lang) {
                AppLanguage.ENGLISH -> AppLanguage.TELUGU
                AppLanguage.TELUGU -> AppLanguage.HINDI
                AppLanguage.HINDI -> AppLanguage.ENGLISH
            }
            val updatedCtx = ctx.copy(language = nextLang)
            val confirmPrefix = when (nextLang) {
                AppLanguage.TELUGU -> "భాష తెలుగుకు మార్చబడింది. "
                AppLanguage.HINDI -> "भाषा हिंदी में बदल दी गई है। "
                AppLanguage.ENGLISH -> "Language switched to English. "
            }
            return IvrTransition(
                nextState = IvrMenuState.MAIN_MENU,
                spokenPrompt = confirmPrefix + mainMenuPrompt(nextLang),
                selectedSpecialty = ctx.selectedSpecialty,
                sideEffect = IvrSideEffect.SwitchLanguage(nextLang),
                menuHints = mainMenuHints(nextLang)
            )
        }

        // Global Back / Main Menu
        if (clean == "*" && currentState != IvrMenuState.MAIN_MENU && currentState != IvrMenuState.IDLE && currentState != IvrMenuState.ENDED) {
            return startCall(ctx)
        }

        return when (currentState) {
            IvrMenuState.IDLE, IvrMenuState.ENDED -> startCall(ctx)

            IvrMenuState.MAIN_MENU -> when (clean) {
                "1" -> IvrTransition(
                    nextState = IvrMenuState.BOOK_SPECIALTY,
                    spokenPrompt = when (lang) {
                        AppLanguage.TELUGU -> "స్లాట్ బుకింగ్: సాధారణ వైద్యుని కోసం 1, పిల్లల వైద్యుని కోసం 2, గుండె లేదా చెకప్ కోసం 3 నొక్కండి. వెనుకకు వెళ్ళడానికి * నొక్కండి."
                        AppLanguage.HINDI -> "स्लॉट बुकिंग: सामान्य डॉक्टर के लिए 1, बच्चों के डॉक्टर के लिए 2, हृदय या जांच के लिए 3 दबाएं। वापस जाने के लिए * दबाएं।"
                        AppLanguage.ENGLISH -> "Appointment Booking: Press 1 for General Physician, 2 for Pediatrics, or 3 for Cardiology / Health Check. Press star to go back."
                    },
                    selectedSpecialty = ctx.selectedSpecialty,
                    menuHints = listOf("1" to "General", "2" to "Pediatrics", "3" to "Cardiology", "*" to "Back")
                )

                "2" -> {
                    val medSummary = if (ctx.activeMedicationCount > 0) {
                        val names = ctx.activeMedicationNames.take(3).joinToString(", ")
                        when (lang) {
                            AppLanguage.TELUGU -> "మీకు ${ctx.activeMedicationCount} చురుకైన మందులు ఉన్నాయి: $names. "
                            AppLanguage.HINDI -> "आपकी ${ctx.activeMedicationCount} सक्रिय दवाएं हैं: $names। "
                            AppLanguage.ENGLISH -> "You have ${ctx.activeMedicationCount} active medicines: $names. "
                        }
                    } else ""
                    IvrTransition(
                        nextState = IvrMenuState.MED_REMINDER_MENU,
                        spokenPrompt = medSummary + when (lang) {
                            AppLanguage.TELUGU -> "మందుల రిమైండర్ సెట్ చేయడానికి: ఉదయం 8 గంటలకు 1, రాత్రి 8:30 కి 2 నొక్కండి. వెనుకకు * నొక్కండి."
                            AppLanguage.HINDI -> "दवा रिमाइंडर सेट करने के लिए: सुबह 8 बजे के लिए 1, रात 8:30 बजे के लिए 2 दबाएं। वापस * दबाएं।"
                            AppLanguage.ENGLISH -> "To set a daily tablet reminder: Press 1 for 8:00 AM, or Press 2 for 8:30 PM. Press star for main menu."
                        },
                        selectedSpecialty = ctx.selectedSpecialty,
                        menuHints = listOf("1" to "8 AM Dose", "2" to "8:30 PM Dose", "*" to "Back")
                    )
                }

                "3" -> buildNearestHospitalResult(ctx)

                "4" -> buildEmergencyEscalation(ctx)

                "5" -> buildAppointmentsInfo(ctx)

                "0" -> startCall(ctx)

                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.BOOK_SPECIALTY -> when (clean) {
                "1", "2", "3" -> {
                    val specialty = when (clean) {
                        "1" -> "General Physician"
                        "2" -> "Pediatrics"
                        else -> "Cardiology"
                    }
                    IvrTransition(
                        nextState = IvrMenuState.BOOK_SLOT,
                        spokenPrompt = when (lang) {
                            AppLanguage.TELUGU -> "$specialty ఎంచుకోబడింది. రేపు (${ctx.tomorrowDate}) స్లాట్ కోసం: ఉదయం 9:30 కి 1, మధ్యాహ్నం 2 గంటలకు 2, సాయంత్రం 5:30 కి 3 నొక్కండి."
                            AppLanguage.HINDI -> "$specialty चुना गया। कल (${ctx.tomorrowDate}) के स्लॉट के लिए: सुबह 9:30 के लिए 1, दोपहर 2 बजे के लिए 2, शाम 5:30 के लिए 3 दबाएं।"
                            AppLanguage.ENGLISH -> "$specialty selected. For tomorrow (${ctx.tomorrowDate}), press 1 for Morning 09:30 AM, 2 for Afternoon 02:00 PM, or 3 for Evening 05:30 PM."
                        },
                        selectedSpecialty = specialty,
                        menuHints = listOf("1" to "09:30 AM", "2" to "02:00 PM", "3" to "05:30 PM", "*" to "Back")
                    )
                }
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.BOOK_SLOT -> when (clean) {
                "1", "2", "3" -> {
                    val time = when (clean) {
                        "1" -> "09:30"
                        "2" -> "14:00"
                        else -> "17:30"
                    }
                    val timeLabel = when (clean) {
                        "1" -> "09:30 AM"
                        "2" -> "02:00 PM"
                        else -> "05:30 PM"
                    }
                    val hospital = ctx.nearestGovernmentHospital ?: ctx.nearestAnyHospital
                    val hospitalName = hospital?.name ?: "Primary Health Centre (Demo)"
                    val hospitalPhone = hospital?.phoneNumber ?: "108"
                    val doctorName = when (ctx.selectedSpecialty) {
                        "Pediatrics" -> "Dr. Lakshmi Narayana"
                        "Cardiology" -> "Dr. Suresh Reddy"
                        else -> "Dr. Kumar (Duty MO)"
                    }
                    val token = generateToken("${ctx.selectedSpecialty}_${ctx.tomorrowDate}_${time}_$hospitalName")
                    val cleanSms = "AarogyaSathi OK! Token: $token | $doctorName (${ctx.selectedSpecialty}) | $hospitalName | ${ctx.tomorrowDate} $timeLabel | Call 108 if urgent."

                    IvrTransition(
                        nextState = IvrMenuState.BOOK_CONFIRMED,
                        spokenPrompt = when (lang) {
                            AppLanguage.TELUGU -> "బుకింగ్ నిర్ధారించబడింది! మీ టోకెన్ నంబర్ $token. $hospitalName వద్ద $doctorName గారితో రేపు $timeLabel స్లాట్ బుక్ అయింది. SMS రసీదు సేవ్ చేయబడింది. మెనూ కోసం * లేదా కాల్ ముగించడానికి # నొక్కండి."
                            AppLanguage.HINDI -> "बुकिंग पक्की हो गई! आपका टोकन नंबर $token है। $hospitalName में $doctorName के साथ कल $timeLabel का स्लॉट बुक हो गया है। SMS रसीद तैयार है। मेनू के लिए * या कॉल काटने के लिए # दबाएं।"
                            AppLanguage.ENGLISH -> "Confirmed! Your token number is $token. Booked with $doctorName at $hospitalName tomorrow at $timeLabel. An SMS receipt has been prepared for your keypad phone. Press star for menu or hash to end call."
                        },
                        selectedSpecialty = ctx.selectedSpecialty,
                        sideEffect = IvrSideEffect.BookAppointment(
                            doctorName = doctorName,
                            specialty = ctx.selectedSpecialty,
                            hospitalName = hospitalName,
                            phone = hospitalPhone,
                            date = ctx.tomorrowDate,
                            time = time,
                            token = token,
                            smsReceipt = cleanSms
                        ),
                        smsReceipt = cleanSms,
                        menuHints = listOf("*" to "Main Menu", "#" to "End Call")
                    )
                }
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.BOOK_CONFIRMED -> when (clean) {
                "0" -> startCall(ctx)
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.MED_REMINDER_MENU -> when (clean) {
                "1", "2" -> {
                    val timeStr = if (clean == "1") "08:00" else "20:30"
                    val label = if (clean == "1") "08:00 AM" else "08:30 PM"
                    val medName = "Daily Medicine (IVR)"
                    val sms = "AarogyaSathi Reminder ON: $medName at $label daily. Reply * to manage in app or call $RURAL_IVR_DEMO_NUMBER."
                    IvrTransition(
                        nextState = IvrMenuState.BOOK_CONFIRMED,
                        spokenPrompt = when (lang) {
                            AppLanguage.TELUGU -> "రోజువారీ $label మందుల రిమైండర్ సెట్ చేయబడింది. SMS నిర్ధారణ సిద్ధంగా ఉంది. ప్రధాన మెనూకు * నొక్కండి."
                            AppLanguage.HINDI -> "रोजाना $label का दवा रिमाइंडर सेट कर दिया गया है। SMS पुष्टि तैयार है। मुख्य मेनू के लिए * दबाएं।"
                            AppLanguage.ENGLISH -> "Done! Daily medication reminder scheduled for $label and saved to your health reminders. Press star for main menu or hash to end call."
                        },
                        selectedSpecialty = ctx.selectedSpecialty,
                        sideEffect = IvrSideEffect.CreateMedicationReminder(
                            medicineName = medName,
                            dosage = "1 dose",
                            timeString = timeStr,
                            smsReceipt = sms
                        ),
                        smsReceipt = sms,
                        menuHints = listOf("*" to "Main Menu", "#" to "End Call")
                    )
                }
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.HOSPITAL_RESULT -> when (clean) {
                "1" -> {
                    val hospital = ctx.nearestGovernmentHospital ?: ctx.nearestAnyHospital
                    val phone = hospital?.phoneNumber ?: "108"
                    IvrTransition(
                        nextState = IvrMenuState.HOSPITAL_RESULT,
                        spokenPrompt = when (lang) {
                            AppLanguage.TELUGU -> "${hospital?.name ?: "సమీప ఆసుపత్రి"} నంబర్ $phone కు డయల్ చేస్తున్నాము."
                            AppLanguage.HINDI -> "${hospital?.name ?: "निकटतम अस्पताल"} के नंबर $phone पर डायल किया जा रहा है।"
                            AppLanguage.ENGLISH -> "Opening dialer for ${hospital?.name ?: "nearest hospital"} at $phone."
                        },
                        selectedSpecialty = ctx.selectedSpecialty,
                        sideEffect = IvrSideEffect.DialPhone(phone),
                        menuHints = listOf("1" to "Call Again", "*" to "Main Menu", "#" to "End")
                    )
                }
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.EMERGENCY_HOLD -> when (clean) {
                "1" -> IvrTransition(
                    nextState = IvrMenuState.EMERGENCY_HOLD,
                    spokenPrompt = when (lang) {
                        AppLanguage.TELUGU -> "108 అత్యవసర అంబులెన్స్ డయలర్ తెరవబడుతోంది. దయచేసి ప్రశాంతంగా ఉండండి."
                        AppLanguage.HINDI -> "108 आपातकालीन एम्बुलेंस डायलर खोला जा रहा है। कृपया शांत रहें।"
                        AppLanguage.ENGLISH -> "Opening 108 Emergency Ambulance dialer now. Stay calm and share your landmark."
                    },
                    selectedSpecialty = ctx.selectedSpecialty,
                    sideEffect = IvrSideEffect.DialPhone("108"),
                    menuHints = listOf("1" to "Dial 108", "2" to "SOS SMS", "*" to "Menu")
                )
                "2" -> IvrTransition(
                    nextState = IvrMenuState.EMERGENCY_HOLD,
                    spokenPrompt = when (lang) {
                        AppLanguage.TELUGU -> "మీ కుటుంబ సభ్యులకు అత్యవసర SMS పంపడానికి సిద్ధం చేస్తోంది."
                        AppLanguage.HINDI -> "आपके परिवार को आपातकालीन SMS भेजने की तैयारी की जा रही है।"
                        AppLanguage.ENGLISH -> "Preparing live GPS SOS SMS alert to your emergency contact."
                    },
                    selectedSpecialty = ctx.selectedSpecialty,
                    sideEffect = IvrSideEffect.TriggerSosSms,
                    menuHints = listOf("1" to "Dial 108", "2" to "SOS SMS", "*" to "Menu")
                )
                else -> invalidKey(currentState, ctx)
            }

            IvrMenuState.APPOINTMENTS_INFO -> when (clean) {
                "1" -> {
                    val hospitalName = ctx.nearestGovernmentHospital?.name ?: "District Health Centre"
                    val token = generateToken("checkup_${ctx.tomorrowDate}")
                    val sms = "AarogyaSathi Checkup Booked! Token: $token | Preventive Health Checkup | $hospitalName | ${ctx.tomorrowDate} 10:00 AM."
                    IvrTransition(
                        nextState = IvrMenuState.BOOK_CONFIRMED,
                        spokenPrompt = when (lang) {
                            AppLanguage.TELUGU -> "రేపు ఉదయం 10:00 గంటలకు ఆరోగ్య పరీక్ష బుక్ చేయబడింది. టోకెన్ $token."
                            AppLanguage.HINDI -> "कल सुबह 10:00 बजे स्वास्थ्य जांच बुक कर दी गई है। टोकन $token।"
                            AppLanguage.ENGLISH -> "Preventive Health Checkup scheduled tomorrow at 10:00 AM at $hospitalName. Token $token."
                        },
                        selectedSpecialty = ctx.selectedSpecialty,
                        sideEffect = IvrSideEffect.CreateCheckupReminder(
                            checkupType = "Preventive Health Checkup",
                            date = ctx.tomorrowDate,
                            timeString = "10:00",
                            hospitalName = hospitalName,
                            smsReceipt = sms
                        ),
                        smsReceipt = sms,
                        menuHints = listOf("*" to "Main Menu", "#" to "End Call")
                    )
                }
                else -> invalidKey(currentState, ctx)
            }
        }
    }

    /**
     * Allows callers on the IVR call to speak naturally (e.g., "book morning slot", "chest pain", "nearest hospital").
     */
    fun handleVoiceCommand(
        spokenText: String,
        currentState: IvrMenuState,
        ctx: IvrContextSnapshot
    ): IvrTransition {
        val lower = spokenText.lowercase().trim()
        val triage = EmergencyTriageEngine.assess(spokenText, ctx.language)
        if (triage != null && triage.shouldShowSosActions) {
            return buildEmergencyEscalation(ctx)
        }
        return when {
            lower.contains("telugu") || lower.contains("తెలుగు") ->
                handleKey("9", currentState, ctx.copy(language = AppLanguage.ENGLISH))
            lower.contains("hindi") || lower.contains("हिंदी") ->
                handleKey("9", currentState, ctx.copy(language = AppLanguage.TELUGU))
            lower.contains("english") ->
                handleKey("9", currentState, ctx.copy(language = AppLanguage.HINDI))
            lower.contains("108") || lower.contains("emergency") || lower.contains("ambulance") || lower.contains("అత్యవసర") || lower.contains("आपातकाल") ->
                handleKey("4", IvrMenuState.MAIN_MENU, ctx)
            lower.contains("hospital") || lower.contains("govt") || lower.contains("government") || lower.contains("ఆసుపత్రి") || lower.contains("अस्पताल") ->
                handleKey("3", IvrMenuState.MAIN_MENU, ctx)
            lower.contains("medicine") || lower.contains("tablet") || lower.contains("reminder") || lower.contains("మందు") || lower.contains("दवा") -> {
                if (lower.contains("morning") || lower.contains("8 am")) {
                    handleKey("1", IvrMenuState.MED_REMINDER_MENU, ctx)
                } else if (lower.contains("night") || lower.contains("evening")) {
                    handleKey("2", IvrMenuState.MED_REMINDER_MENU, ctx)
                } else {
                    handleKey("2", IvrMenuState.MAIN_MENU, ctx)
                }
            }
            lower.contains("morning") || lower.contains("9:30") || lower.contains("ఉదయం") || lower.contains("सुबह") ->
                handleKey("1", IvrMenuState.BOOK_SLOT, ctx)
            lower.contains("afternoon") || lower.contains("2 pm") || lower.contains("మధ్యాహ్నం") || lower.contains("दोपहर") ->
                handleKey("2", IvrMenuState.BOOK_SLOT, ctx)
            lower.contains("evening") || lower.contains("5:30") || lower.contains("సాయంత్రం") || lower.contains("शाम") ->
                handleKey("3", IvrMenuState.BOOK_SLOT, ctx)
            lower.contains("book") || lower.contains("appointment") || lower.contains("slot") || lower.contains("doctor") || lower.contains("డాక్టర్") || lower.contains("बुकिंग") ->
                handleKey("1", IvrMenuState.MAIN_MENU, ctx)
            lower.contains("checkup") || lower.contains("upcoming") || lower.contains("status") ->
                handleKey("5", IvrMenuState.MAIN_MENU, ctx)
            lower.contains("repeat") || lower.contains("menu") ->
                startCall(ctx)
            lower.contains("bye") || lower.contains("hang up") || lower.contains("end") ->
                handleKey("#", currentState, ctx)
            else -> invalidKey(currentState, ctx)
        }
    }

    private fun buildNearestHospitalResult(ctx: IvrContextSnapshot): IvrTransition {
        val h = ctx.nearestGovernmentHospital ?: ctx.nearestAnyHospital
        val lang = ctx.language
        val name = h?.name ?: "District Government Hospital"
        val dist = h?.formattedDistance ?: "nearby"
        val phone = h?.phoneNumber ?: "108"
        val sms = "AarogyaSathi Nearby: $name ($dist). Phone: $phone. For ambulance dial 108."
        return IvrTransition(
            nextState = IvrMenuState.HOSPITAL_RESULT,
            spokenPrompt = when (lang) {
                AppLanguage.TELUGU -> "సమీప ఆసుపత్రి: $name, దూరం $dist. ఫోన్: $phone. కాల్ చేయడానికి 1, మెనూ కోసం * నొక్కండి."
                AppLanguage.HINDI -> "निकटतम अस्पताल: $name, दूरी $dist। फोन: $phone। कॉल करने के लिए 1, मेनू के लिए * दबाएं।"
                AppLanguage.ENGLISH -> "Nearest verified facility: $name, $dist away. Phone: $phone. Press 1 to dial this hospital or star for main menu."
            },
            selectedSpecialty = ctx.selectedSpecialty,
            smsReceipt = sms,
            menuHints = listOf("1" to "Call Hospital", "*" to "Main Menu", "#" to "End Call")
        )
    }

    private fun buildEmergencyEscalation(ctx: IvrContextSnapshot): IvrTransition {
        val h = ctx.nearestGovernmentHospital ?: ctx.nearestAnyHospital
        val nearestText = h?.let { "${it.name} (${it.formattedDistance})" } ?: "nearest emergency centre"
        return IvrTransition(
            nextState = IvrMenuState.EMERGENCY_HOLD,
            spokenPrompt = when (ctx.language) {
                AppLanguage.TELUGU -> "అత్యవసర హెచ్చరిక! వెంటనే 108 అంబులెన్స్‌కు కాల్ చేయడానికి 1 నొక్కండి. SOS SMS కోసం 2 నొక్కండి. సమీప ఆసుపత్రి: $nearestText."
                AppLanguage.HINDI -> "आपातकालीन चेतावनी! तुरंत 108 एम्बुलेंस कॉल के लिए 1 दबाएं। SOS SMS के लिए 2 दबाएं। नजदीकी अस्पताल: $nearestText।"
                AppLanguage.ENGLISH -> "Emergency Alert! Press 1 now to dial 108 Ambulance immediately, or Press 2 to prepare an SOS SMS alert. Nearest trauma hospital: $nearestText. (Non-diagnostic triage only.)"
            },
            selectedSpecialty = ctx.selectedSpecialty,
            menuHints = listOf("1" to "Dial 108", "2" to "SOS SMS", "*" to "Main Menu")
        )
    }

    private fun buildAppointmentsInfo(ctx: IvrContextSnapshot): IvrTransition {
        val lang = ctx.language
        val detail = ctx.nextAppointmentSummary
        val prompt = if (ctx.upcomingAppointmentCount > 0 && !detail.isNullOrBlank()) {
            when (lang) {
                AppLanguage.TELUGU -> "మీకు ${ctx.upcomingAppointmentCount} రాబోయే అపాయింట్‌మెంట్లు ఉన్నాయి. తదుపరిది: $detail. ఆరోగ్య చెకప్ బుక్ చేయడానికి 1, మెనూకు * నొక్కండి."
                AppLanguage.HINDI -> "आपके ${ctx.upcomingAppointmentCount} आगामी अपॉइंटमेंट हैं। अगला: $detail। स्वास्थ्य जांच बुक करने के लिए 1, मेनू के लिए * दबाएं।"
                AppLanguage.ENGLISH -> "You have ${ctx.upcomingAppointmentCount} upcoming appointment(s). Next: $detail. Press 1 to book a Preventive Health Checkup, or star for menu."
            }
        } else {
            when (lang) {
                AppLanguage.TELUGU -> "ప్రస్తుతం మీకు రాబోయే అపాయింట్‌మెంట్లు లేవు. ఆరోగ్య చెకప్ బుక్ చేయడానికి 1, మెనూకు * నొక్కండి."
                AppLanguage.HINDI -> "अभी आपका कोई आगामी अपॉइंटमेंट नहीं है। स्वास्थ्य जांच बुक करने के लिए 1, मेनू के लिए * दबाएं।"
                AppLanguage.ENGLISH -> "You currently have no upcoming appointments. Press 1 to book a Preventive Health Checkup tomorrow at 10:00 AM, or star for main menu."
            }
        }
        return IvrTransition(
            nextState = IvrMenuState.APPOINTMENTS_INFO,
            spokenPrompt = prompt,
            selectedSpecialty = ctx.selectedSpecialty,
            menuHints = listOf("1" to "Book Checkup", "*" to "Main Menu", "#" to "End Call")
        )
    }

    private fun invalidKey(currentState: IvrMenuState, ctx: IvrContextSnapshot): IvrTransition {
        return IvrTransition(
            nextState = currentState,
            spokenPrompt = when (ctx.language) {
                AppLanguage.TELUGU -> "తప్పు కీ. దయచేసి సరైన నంబర్ నొక్కండి లేదా మెనూ కోసం * నొక్కండి."
                AppLanguage.HINDI -> "अमान्य बटन। कृपया सही संख्या दबाएं या मेनू के लिए * दबाएं।"
                AppLanguage.ENGLISH -> "Sorry, that key is not valid here. Please press a listed digit, or star for main menu."
            },
            selectedSpecialty = ctx.selectedSpecialty,
            menuHints = if (currentState == IvrMenuState.MAIN_MENU) mainMenuHints(ctx.language) else listOf("*" to "Main Menu", "#" to "End")
        )
    }

    fun mainMenuPrompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.TELUGU -> "నమస్కారం! ఆరోగ్యసాథి గ్రామీణ AI హెల్ప్‌లైన్ (డెమో). డాక్టర్ స్లాట్ బుకింగ్ కోసం 1, మందుల రిమైండర్ కోసం 2, సమీప ఆసుపత్రి కోసం 3, అత్యవసర 108 కోసం 4, అపాయింట్‌మెంట్ల కోసం 5, భాష మార్చడానికి 9, మళ్ళీ వినడానికి 0 నొక్కండి."
        AppLanguage.HINDI -> "नमस्ते! आरोग्यसाथी ग्रामीण AI हेल्पलाइन (डेमो)। डॉक्टर स्लॉट बुकिंग के लिए 1, दवा रिमाइंडर के लिए 2, नजदीकी अस्पताल के लिए 3, आपातकाल 108 के लिए 4, अपॉइंटमेंट जांचने के लिए 5, भाषा बदलने के लिए 9, दोबारा सुनने के लिए 0 दबाएं।"
        AppLanguage.ENGLISH -> "Welcome to AarogyaSathi Rural AI Helpline (Showcase). Press 1 to book a doctor slot, 2 for medicine reminders, 3 for nearest hospital, 4 for 108 emergency triage, 5 for upcoming appointments, 9 to switch language, or 0 to repeat."
    }

    fun mainMenuHints(lang: AppLanguage): List<Pair<String, String>> = when (lang) {
        AppLanguage.TELUGU -> listOf("1" to "స్లాట్", "2" to "మందులు", "3" to "ఆసుపత్రి", "4" to "108", "5" to "చెకప్", "9" to "భాష")
        AppLanguage.HINDI -> listOf("1" to "बुकिंग", "2" to "दवा", "3" to "अस्पताल", "4" to "108", "5" to "जांच", "9" to "भाषा")
        AppLanguage.ENGLISH -> listOf("1" to "Book Slot", "2" to "Medicines", "3" to "Hospital", "4" to "108 SOS", "5" to "My Visits", "9" to "Language")
    }
}
