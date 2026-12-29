package com.example.ui.ivr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.ivr.IvrContextSnapshot
import com.example.ai.ivr.IvrMenuState
import com.example.ai.ivr.IvrSideEffect
import com.example.ai.ivr.IvrSpeaker
import com.example.ai.ivr.IvrTranscriptLine
import com.example.ai.ivr.RURAL_IVR_DEMO_NUMBER
import com.example.ai.ivr.RuralIvrEngine
import com.example.data.model.AppLanguage
import com.example.ui.AppViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

private data class KeypadKey(val digit: String, val letters: String)

private val DTMF_KEYS = listOf(
    listOf(KeypadKey("1", "SLOT"), KeypadKey("2", "ABC"), KeypadKey("3", "DEF")),
    listOf(KeypadKey("4", "GHI"), KeypadKey("5", "JKL"), KeypadKey("6", "MNO")),
    listOf(KeypadKey("7", "PQRS"), KeypadKey("8", "TUV"), KeypadKey("9", "LANG")),
    listOf(KeypadKey("*", "MENU"), KeypadKey("0", "RPT"), KeypadKey("#", "END"))
)

private fun dtmfToneFor(key: String): Int = when (key) {
    "1" -> ToneGenerator.TONE_DTMF_1
    "2" -> ToneGenerator.TONE_DTMF_2
    "3" -> ToneGenerator.TONE_DTMF_3
    "4" -> ToneGenerator.TONE_DTMF_4
    "5" -> ToneGenerator.TONE_DTMF_5
    "6" -> ToneGenerator.TONE_DTMF_6
    "7" -> ToneGenerator.TONE_DTMF_7
    "8" -> ToneGenerator.TONE_DTMF_8
    "9" -> ToneGenerator.TONE_DTMF_9
    "*" -> ToneGenerator.TONE_DTMF_S
    "#" -> ToneGenerator.TONE_DTMF_P
    else -> ToneGenerator.TONE_DTMF_0
}

@Composable
fun RuralIvrScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsState()
    val hospitals by viewModel.filteredHospitals.collectAsState()
    val medications by viewModel.medications.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val isSpeaking by viewModel.isVoiceSpeaking.collectAsState()
    val isListening by viewModel.isVoiceListening.collectAsState()
    val isMuted by viewModel.isVoiceMuted.collectAsState()

    var callState by remember { mutableStateOf(IvrMenuState.IDLE) }
    var selectedSpecialty by remember { mutableStateOf("General Physician") }
    var callSeconds by remember { mutableIntStateOf(0) }
    var dialedBuffer by remember { mutableStateOf("") }
    var latestSmsReceipt by remember { mutableStateOf<String?>(null) }
    var savedActionBanner by remember { mutableStateOf<String?>(null) }
    var menuHints by remember { mutableStateOf(RuralIvrEngine.mainMenuHints(language)) }
    var transcript by remember { mutableStateOf<List<IvrTranscriptLine>>(emptyList()) }
    var nextLineId by remember { mutableLongStateOf(1L) }

    val listState = rememberLazyListState()

    // Safe DTMF tone generator for authentic keypad phone beeps
    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_DTMF, 65)
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGenerator?.release()
            } catch (_: Exception) {}
            viewModel.speechManager.stopSpeaking()
        }
    }

    // Live call duration timer
    val isCallActive = callState != IvrMenuState.IDLE && callState != IvrMenuState.ENDED
    LaunchedEffect(isCallActive) {
        if (isCallActive) {
            callSeconds = 0
            while (true) {
                delay(1000L)
                callSeconds++
            }
        }
    }

    LaunchedEffect(transcript.size) {
        if (transcript.isNotEmpty()) {
            listState.animateScrollToItem(transcript.lastIndex)
        }
    }

    fun appendLine(speaker: IvrSpeaker, text: String, keyPressed: String? = null) {
        val id = nextLineId++
        transcript = transcript + IvrTranscriptLine(id = id, speaker = speaker, text = text, keyPressed = keyPressed)
    }

    fun buildContextSnapshot(overrideLang: AppLanguage = language): IvrContextSnapshot {
        val activeMeds = medications.filter { it.isActive }
        val upcomingAppts = appointments.filter { !it.isCompleted }
        val nextAppt = upcomingAppts.firstOrNull()
        return IvrContextSnapshot(
            language = overrideLang,
            hospitals = hospitals,
            activeMedicationCount = activeMeds.size,
            activeMedicationNames = activeMeds.map { it.medicineName },
            upcomingAppointmentCount = upcomingAppts.size,
            nextAppointmentSummary = nextAppt?.let {
                "${it.doctorName} at ${it.hospitalClinicName} on ${it.appointmentDate} ${it.appointmentTime}"
            },
            patientName = viewModel.userProfileName.value.ifBlank { "Caller" },
            selectedSpecialty = selectedSpecialty
        )
    }

    fun applyTransition(transition: com.example.ai.ivr.IvrTransition, langForSpeech: AppLanguage) {
        callState = transition.nextState
        selectedSpecialty = transition.selectedSpecialty
        menuHints = transition.menuHints
        transition.smsReceipt?.let { latestSmsReceipt = it }

        var activeSpeechLang = langForSpeech
        when (val fx = transition.sideEffect) {
            is IvrSideEffect.BookAppointment -> {
                viewModel.createAppointment(
                    doctorName = fx.doctorName,
                    hospitalName = fx.hospitalName,
                    date = fx.date,
                    time = fx.time,
                    doctorPhone = fx.phone,
                    notes = "Booked via Gramin IVR Call • Token: ${fx.token}",
                    departureOffsetMinutes = 45
                )
                savedActionBanner = "Booked & Saved to App • Token ${fx.token}"
                appendLine(IvrSpeaker.SYSTEM, "Real appointment saved: ${fx.doctorName} (${fx.specialty}) • ${fx.date} ${fx.time} • Token ${fx.token}")
            }
            is IvrSideEffect.CreateMedicationReminder -> {
                viewModel.createMedication(
                    name = fx.medicineName,
                    dosage = fx.dosage,
                    time = fx.timeString,
                    frequency = "DAILY",
                    startDate = com.example.ai.ivr.defaultTomorrowDate(),
                    endDate = "",
                    notes = "Scheduled via Gramin IVR Call"
                )
                savedActionBanner = "Daily Reminder Saved • ${fx.timeString}"
                appendLine(IvrSpeaker.SYSTEM, "Real medication reminder saved for ${fx.timeString} daily")
            }
            is IvrSideEffect.CreateCheckupReminder -> {
                viewModel.createCheckup(
                    checkupType = fx.checkupType,
                    date = fx.date,
                    time = fx.timeString,
                    doctorName = "Duty Medical Officer",
                    hospitalName = fx.hospitalName,
                    intervals = "7d,1d,1h",
                    notes = "Booked via Gramin IVR Call"
                )
                savedActionBanner = "Health Checkup Saved • ${fx.date}"
                appendLine(IvrSpeaker.SYSTEM, "Real checkup reminder saved for ${fx.date} ${fx.timeString}")
            }
            is IvrSideEffect.DialPhone -> {
                appendLine(IvrSpeaker.SYSTEM, "Launching phone dialer: ${fx.phoneNumber}")
                viewModel.routesRepository.makePhoneCall(fx.phoneNumber)
            }
            is IvrSideEffect.TriggerSosSms -> {
                appendLine(IvrSpeaker.SYSTEM, "Preparing emergency SOS SMS with live GPS")
                viewModel.sendEmergencySosSms(context)
            }
            is IvrSideEffect.SwitchLanguage -> {
                activeSpeechLang = fx.language
                viewModel.setLanguage(fx.language)
            }
            is IvrSideEffect.EndCall -> {
                viewModel.speechManager.stopSpeaking()
            }
            null -> Unit
        }

        appendLine(IvrSpeaker.AI_IVR, transition.spokenPrompt)
        if (transition.nextState != IvrMenuState.ENDED) {
            viewModel.speechManager.speak(transition.spokenPrompt, activeSpeechLang)
        }
    }

    fun startIvrCall() {
        transcript = emptyList()
        dialedBuffer = ""
        latestSmsReceipt = null
        savedActionBanner = null
        val t = RuralIvrEngine.startCall(buildContextSnapshot())
        appendLine(IvrSpeaker.SYSTEM, "Connected to $RURAL_IVR_DEMO_NUMBER (Interactive Showcase)")
        applyTransition(t, language)
    }

    fun onKeypadPress(key: String) {
        try {
            toneGenerator?.startTone(dtmfToneFor(key), 140)
        } catch (_: Exception) {}

        if (!isCallActive) {
            dialedBuffer = (dialedBuffer + key).takeLast(12)
            return
        }

        dialedBuffer = (dialedBuffer + key).takeLast(8)
        appendLine(IvrSpeaker.CALLER_DTMF, "Pressed key [$key]", keyPressed = key)
        val t = RuralIvrEngine.handleKey(key, callState, buildContextSnapshot())
        applyTransition(t, language)
    }

    fun onVoiceInput(spokenText: String) {
        if (!isCallActive) {
            startIvrCall()
        }
        appendLine(IvrSpeaker.CALLER_VOICE, "\"$spokenText\"")
        val t = RuralIvrEngine.handleVoiceCommand(spokenText, callState, buildContextSnapshot())
        applyTransition(t, language)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.speechManager.startListening(language) { recognized ->
                if (recognized.isNotBlank()) onVoiceInput(recognized)
            }
        } else {
            Toast.makeText(context, "Microphone permission denied. Use the keypad!", Toast.LENGTH_SHORT).show()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ivrPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking || isListening) 1.16f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking || isListening) 550 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val formattedTimer = String.format(Locale.US, "%02d:%02d", callSeconds / 60, callSeconds % 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A192F), Color(0xFF0F2942), Color(0xFF0B1F33))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("rural_ivr_screen")
    ) {
        // Top Call Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                viewModel.speechManager.stopSpeaking()
                onBackClick()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gramin AI Keypad Call",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Showcase Simulator • No Internet Needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF5EEAD4)
                )
            }

            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.clickable {
                    if (isCallActive) {
                        onKeypadPress("9")
                    } else {
                        val next = when (language) {
                            AppLanguage.ENGLISH -> AppLanguage.TELUGU
                            AppLanguage.TELUGU -> AppLanguage.HINDI
                            AppLanguage.HINDI -> AppLanguage.ENGLISH
                        }
                        viewModel.setLanguage(next)
                    }
                }
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.TELUGU -> "తెలుగు"
                        AppLanguage.HINDI -> "हिंदी"
                        AppLanguage.ENGLISH -> "EN"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(onClick = { viewModel.speechManager.toggleMute() }) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute AI Voice" else "Mute AI Voice",
                    tint = if (isMuted) Color(0xFFFCA5A5) else Color.White
                )
            }
        }

        // Caller ID & Pulse Ring
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (callState == IvrMenuState.EMERGENCY_HOLD) HealthEmergency.copy(alpha = 0.3f)
                            else HealthTeal.copy(alpha = 0.25f)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (callState == IvrMenuState.EMERGENCY_HOLD) HealthEmergency
                            else HealthTeal
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = RURAL_IVR_DEMO_NUMBER,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (isCallActive) Color(0xFF10B981).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when {
                                isCallActive && isSpeaking -> "AI SPEAKING"
                                isCallActive && isListening -> "LISTENING"
                                isCallActive -> "LIVE • $formattedTimer"
                                callState == IvrMenuState.ENDED -> "ENDED"
                                else -> "READY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (isCallActive) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "For 2G Keypad Phones • Toll-Free Concept Demo",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        // Saved DB Confirmation Banner
        AnimatedVisibility(visible = savedActionBanner != null) {
            savedActionBanner?.let { banner ->
                Surface(
                    color = Color(0xFF065F46),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Live Transcript Panel
        Surface(
            color = Color.Black.copy(alpha = 0.28f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            if (transcript.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Dialpad,
                        contentDescription = null,
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "How Rural Keypad AI Works",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap the green Call button to simulate a toll-free 2G feature-phone call. Press keypad digits (1–9, *, 0, #) or speak in English, Telugu, or Hindi to book real appointments, set medicine reminders, find nearby hospitals, or trigger 108 SOS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transcript, key = { it.id }) { line ->
                        when (line.speaker) {
                            IvrSpeaker.SYSTEM -> {
                                Text(
                                    text = "• ${line.text}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93C5FD),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                            IvrSpeaker.CALLER_DTMF, IvrSpeaker.CALLER_VOICE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        color = HealthTeal.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            IvrSpeaker.AI_IVR -> {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.widthIn(max = 310.dp)
                                    ) {
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2G Feature-Phone SMS Receipt Card inside transcript
                    latestSmsReceipt?.let { sms ->
                        item(key = "sms_receipt") {
                            Surface(
                                color = Color(0xFF1E293B),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Sms, null, tint = Color(0xFF5EEAD4), modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "2G Keypad SMS Receipt (Preview)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF5EEAD4)
                                        )
                                        Text(
                                            text = sms,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = Color.White
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, sms)
                                            }
                                            try {
                                                context.startActivity(Intent.createChooser(share, "Share SMS Receipt"))
                                            } catch (_: Exception) {}
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Share, "Share SMS", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Quick Hints (active digits or voice demo phrases)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isCallActive) {
                menuHints.forEach { (digit, label) ->
                    Surface(
                        color = if (digit == "4" || label.contains("108")) HealthEmergency.copy(alpha = 0.85f)
                        else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { onKeypadPress(digit) }
                    ) {
                        Text(
                            text = "[$digit] $label",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            } else {
                listOf("Book morning slot", "Nearest hospital", "Chest pain").forEach { phrase ->
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { onVoiceInput(phrase) }
                    ) {
                        Text(
                            text = "Say: \"$phrase\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCCFBF1),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Classic 12-key DTMF Feature-Phone Keypad
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DTMF_KEYS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { k ->
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onKeypadPress(k.digit) }
                                .testTag("ivr_key_${k.digit}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = k.digit,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = if (k.digit == "#") Color(0xFFFCA5A5) else Color.White
                                )
                                Text(
                                    text = k.letters,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Call Controls: Voice Speak + Start/End Call + Repeat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledIconButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            viewModel.speechManager.startListening(language) { recognized ->
                                if (recognized.isNotBlank()) onVoiceInput(recognized)
                            }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isListening) HealthEmergency else Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak on call", tint = Color.White)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text("Speak", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledIconButton(
                    onClick = {
                        if (isCallActive) {
                            onKeypadPress("#")
                        } else {
                            startIvrCall()
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isCallActive) HealthEmergency else Color(0xFF10B981)
                    ),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("ivr_call_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isCallActive) Icons.Default.CallEnd else Icons.Default.Call,
                        contentDescription = if (isCallActive) "End Call" else "Start Showcase Call",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isCallActive) "End" else "Call AI",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledIconButton(
                    onClick = {
                        if (isCallActive) onKeypadPress("0") else startIvrCall()
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Repeat Menu", tint = Color.White)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text("Repeat", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}
