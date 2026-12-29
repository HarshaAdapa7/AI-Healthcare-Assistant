package com.example.ui.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.IntentType
import com.example.ai.StructuredAIOutput
import com.example.ai.TriageLevel
import com.example.data.entity.ReminderItemType
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.Hospital
import com.example.data.model.MessageSender
import com.example.ui.AppViewModel
import com.example.ui.AssistantMode
import com.example.ui.components.LocalizedStrings
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AssistantScreen(
    viewModel: AppViewModel,
    onNavigateToDetails: (Hospital) -> Unit,
    onNavigateToRoute: (Hospital) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isAiThinking by viewModel.isAiThinking.collectAsState()
    val assistantMode by viewModel.assistantMode.collectAsState()
    val isVoiceListening by viewModel.isVoiceListening.collectAsState()
    val isVoiceSpeaking by viewModel.isVoiceSpeaking.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var autoReadAloud by remember { mutableStateOf(true) }
    var lastSpokenMsgId by remember { mutableStateOf<String?>(null) }
    var activeSpeakingMsgId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.speechManager.startListening(language) { spoken ->
                if (spoken.isNotBlank()) {
                    viewModel.sendAiMessage(spoken)
                }
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice commands.", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.speechManager.stopSpeaking()
        }
    }

    LaunchedEffect(chatMessages.size, isAiThinking) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size)
            val latest = chatMessages.last()
            if (autoReadAloud && latest.sender == MessageSender.ASSISTANT && latest.id != lastSpokenMsgId && chatMessages.size > 1) {
                lastSpokenMsgId = latest.id
                activeSpeakingMsgId = latest.id
                val prefix = latest.triageAssessment?.let { "${it.title}. " }.orEmpty()
                viewModel.speechManager.speak(cleanForSpeech(prefix + latest.text), language)
            }
        }
    }

    LaunchedEffect(isVoiceSpeaking) {
        if (!isVoiceSpeaking) {
            activeSpeakingMsgId = null
        }
    }

    val suggestionChips = remember(language, assistantMode) {
        if (assistantMode == AssistantMode.REMINDER_AGENT) {
            when (language) {
                AppLanguage.TELUGU -> listOf(
                    "రోజూ రాత్రి 8 గంటలకు విటమిన్ డి మందు గుర్తు చేయండి",
                    "రేపు ఉదయం 10 గంటలకు డాక్టర్ రవి తో అపాయింట్‌మెంట్",
                    "అక్టోబర్ 15 న రక్తపోటు పరీక్ష చెకప్",
                    "ప్రతి ఉదయం 7 గంటలకు థైరానార్మ్ 50mcg"
                )
                AppLanguage.HINDI -> listOf(
                    "रोजाना रात 8 बजे विटामिन डी दवाई याद दिलाएं",
                    "कल सुबह 10 बजे डॉ. रवि से अपॉइंटमेंट",
                    "15 अक्टूबर को रक्तचाप चेकअप",
                    "हर सुबह 7 बजे थायरोनॉर्म 50mcg"
                )
                AppLanguage.ENGLISH -> listOf(
                    "Remind me to take Vitamin D every day at 8 PM for 30 days",
                    "I have a doctor appointment with Dr. Ravi tomorrow at 10 AM",
                    "My next blood pressure checkup is on October 15 at 11 AM",
                    "Take Metformin 500mg daily at 8:00 AM"
                )
            }
        } else {
            when (language) {
                AppLanguage.TELUGU -> listOf(
                    "Tip : పాము కాటు వేస్తే ఏమి చేయాలి?",
                    "అతి సమీప ఆసుపత్రి ఏది?",
                    "ప్రభుత్వ ఆసుపత్రులు చూపించు",
                    "24/7 అత్యవసర సేవలు ఎక్కడ ఉన్నాయి?"
                )
                AppLanguage.HINDI -> listOf(
                    "Tip : सांप काटने पर क्या करें?",
                    "सबसे निकटतम अस्पताल कौन सा है?",
                    "सरकारी अस्पताल दिखाएं",
                    "24/7 आपातकालीन सेवा कहां है?"
                )
                AppLanguage.ENGLISH -> listOf(
                    "Tip : What to do if snake bites me",
                    "Where is the nearest hospital?",
                    "Show government hospitals",
                    "Which facility has 24/7 emergency care?"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(HealthTeal),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Personalized Health AI",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (assistantMode == AssistantMode.REMINDER_AGENT) "⚡ Offline On-Device • Private & Local" else "🌐 Cloud Gemini AI • Smart Healthcare",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthTeal
                                )
                            }
                        }

                        // Voice-First Auto-Read-Aloud Toggle (for non-literate & elderly accessibility)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (autoReadAloud) HealthTeal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (autoReadAloud) HealthTeal.copy(alpha = 0.45f) else Color.Transparent),
                            modifier = Modifier
                                .clickable {
                                    autoReadAloud = !autoReadAloud
                                    if (!autoReadAloud) {
                                        viewModel.speechManager.stopSpeaking()
                                    }
                                }
                                .testTag("ai_auto_read_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (autoReadAloud) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = if (autoReadAloud) "Auto read aloud on" else "Auto read aloud off",
                                    tint = if (autoReadAloud) HealthTealDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when (language) {
                                        AppLanguage.TELUGU -> if (autoReadAloud) "వినిపించు" else "మ్యూట్"
                                        AppLanguage.HINDI -> if (autoReadAloud) "बोलें" else "म्यूट"
                                        AppLanguage.ENGLISH -> if (autoReadAloud) "Read" else "Muted"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (autoReadAloud) HealthTealDark else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mode Switcher Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = assistantMode == AssistantMode.REMINDER_AGENT,
                            onClick = { viewModel.setAssistantMode(AssistantMode.REMINDER_AGENT) },
                            label = { Text("⏰ Reminders", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                if (assistantMode == AssistantMode.REMINDER_AGENT) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("mode_reminder_agent")
                        )

                        FilterChip(
                            selected = assistantMode == AssistantMode.HOSPITAL_LOCATOR,
                            onClick = { viewModel.setAssistantMode(AssistantMode.HOSPITAL_LOCATOR) },
                            label = { Text("🏥 Hospital Guide", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                if (assistantMode == AssistantMode.HOSPITAL_LOCATOR) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("mode_hospital_guide")
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    // Quick Suggestion Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(suggestionChips) { chipText ->
                            SuggestionChip(
                                onClick = {
                                    viewModel.sendAiMessage(chipText)
                                },
                                label = {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("ai_suggestion_chip")
                            )
                        }
                    }

                    // Input Field & Send Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = if (assistantMode == AssistantMode.REMINDER_AGENT) {
                                        when (language) {
                                            AppLanguage.TELUGU -> "ఉదా: రోజూ రాత్రి 8కి విటమిన్ డి..."
                                            AppLanguage.HINDI -> "उदा: रोज़ाना रात 8 बजे दवाई..."
                                            AppLanguage.ENGLISH -> "e.g. Take Metformin at 8 PM..."
                                        }
                                    } else {
                                        LocalizedStrings.get("search_hint", language)
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HealthTeal,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input")
                        )

                        // 1-Tap Voice Command Mic Button (no typing needed for non-literate users)
                        IconButton(
                            onClick = {
                                if (isVoiceListening) {
                                    viewModel.speechManager.stopListening()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.speechManager.startListening(language) { spoken ->
                                            if (spoken.isNotBlank()) {
                                                viewModel.sendAiMessage(spoken)
                                            }
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isVoiceListening) HealthEmergency else HealthTeal.copy(alpha = 0.14f))
                                .testTag("ai_inline_mic_btn")
                        ) {
                            Icon(
                                imageVector = if (isVoiceListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Speak message",
                                tint = if (isVoiceListening) Color.White else HealthTealDark
                            )
                        }

                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    val text = inputText
                                    inputText = ""
                                    viewModel.sendAiMessage(text)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (inputText.isNotBlank()) HealthTeal else MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("ai_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Safety Disclaimer at chat start
            item {
                SafetyDisclaimerBanner(language = language)
            }

            // Message Bubbles
            items(chatMessages, key = { it.id }) { msg ->
                val isUser = msg.sender == MessageSender.USER
                val isSystem = msg.sender == MessageSender.SYSTEM

                if (isSystem) {
                    // System Notification Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = HealthTealContainer,
                        border = BorderStroke(1.dp, HealthTeal.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = HealthTeal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        ) {
                            if (!isUser) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(HealthTealContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = HealthTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            Card(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) HealthTeal else MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    if (msg.triageAssessment != null) {
                                        val triage = msg.triageAssessment
                                        val isCritical = triage.level == TriageLevel.CRITICAL_CALL_108 || triage.level == TriageLevel.URGENT_ER_NOW
                                        val badgeColor = if (isCritical) HealthEmergency else HealthTeal
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = badgeColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                                .testTag("triage_urgency_card")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = triage.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeColor
                                                )
                                                if (triage.matchedRedFlags.isNotEmpty()) {
                                                    Text(
                                                        text = triage.matchedRedFlags.joinToString(" • "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    text = "Recommended: ${triage.recommendedCare}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = remember(msg.text) { formatBoldMarkdown(msg.text) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 22.sp
                                    )

                                    // 1-Tap Listen / Stop button on every assistant reply (Voice-First Accessibility)
                                    if (!isUser) {
                                        val isThisSpeaking = activeSpeakingMsgId == msg.id && isVoiceSpeaking
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isThisSpeaking) HealthEmergency.copy(alpha = 0.12f) else HealthTeal.copy(alpha = 0.10f),
                                            modifier = Modifier
                                                .clickable {
                                                    if (isThisSpeaking) {
                                                        viewModel.speechManager.stopSpeaking()
                                                        activeSpeakingMsgId = null
                                                    } else {
                                                        activeSpeakingMsgId = msg.id
                                                        val prefix = msg.triageAssessment?.let { "${it.title}. " }.orEmpty()
                                                        viewModel.speechManager.speak(cleanForSpeech(prefix + msg.text), language)
                                                    }
                                                }
                                                .testTag("ai_listen_chip")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isThisSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = if (isThisSpeaking) "Stop audio" else "Listen aloud",
                                                    tint = if (isThisSpeaking) HealthEmergency else HealthTealDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = when (language) {
                                                        AppLanguage.TELUGU -> if (isThisSpeaking) "ఆపండి" else "వినండి"
                                                        AppLanguage.HINDI -> if (isThisSpeaking) "रोकें" else "सुनें"
                                                        AppLanguage.ENGLISH -> if (isThisSpeaking) "Stop" else "Listen"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isThisSpeaking) HealthEmergency else HealthTealDark
                                                )
                                            }
                                        }
                                    }

                                    if (msg.triageAssessment?.shouldShowSosActions == true) {
                                        val ctx = androidx.compose.ui.platform.LocalContext.current
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.callAmbulance() },
                                                colors = ButtonDefaults.buttonColors(containerColor = HealthEmergency),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).testTag("triage_call_108_btn")
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Call 108", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.sendEmergencySosSms(ctx) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).testTag("triage_sos_sms_btn")
                                            ) {
                                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp), tint = HealthEmergency)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("SOS SMS", color = HealthEmergency, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    // Structured AI Confirmation Card
                                    if (msg.proposal != null && msg.proposal.needsConfirmation) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        StructuredProposalCard(
                                            proposal = msg.proposal,
                                            language = language,
                                            onConfirm = { viewModel.confirmPendingProposal(msg.proposal) },
                                            onDismiss = { viewModel.dismissPendingProposal() }
                                        )
                                    }

                                    // Attached Hospital Suggestion Chips if any
                                    if (msg.suggestedHospitals.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        msg.suggestedHospitals.forEach { h ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onNavigateToDetails(h) },
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = h.name,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "${h.formattedDistance} • ${h.type}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = HealthTeal
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onNavigateToRoute(h) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Navigation,
                                                            contentDescription = "Navigate",
                                                            tint = HealthTeal
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Thinking Indicator
            if (isAiThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HealthTeal
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.TELUGU -> "AarogyaSathi AI ఆలోచిస్తోంది..."
                                AppLanguage.HINDI -> "AarogyaSathi AI सोच रहा है..."
                                AppLanguage.ENGLISH -> "AarogyaSathi AI is processing..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StructuredProposalCard(
    proposal: StructuredAIOutput,
    language: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("structured_proposal_card"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, HealthTeal.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = HealthTealContainer
                ) {
                    Text(
                        text = when (proposal.intent) {
                            IntentType.CREATE_MEDICATION -> "💊 Medication Schedule"
                            IntentType.CREATE_APPOINTMENT -> "👨‍⚕️ Doctor Appointment"
                            IntentType.CREATE_CHECKUP -> "🩺 Health Checkup"
                            else -> "🔔 Healthcare Reminder"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HealthTeal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Requires Confirmation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Details based on intent
            when (proposal.intent) {
                IntentType.CREATE_MEDICATION -> {
                    Text(
                        text = "Medicine: ${proposal.medicineName ?: "Medicine"} (${proposal.dosage ?: "1 dose"})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "⏰ Time: ${proposal.time} • Frequency: ${proposal.frequency ?: "DAILY"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "📅 Duration: ${proposal.startDate} to ${proposal.endDate} (${proposal.durationDays ?: 30} days)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IntentType.CREATE_APPOINTMENT -> {
                    Text(
                        text = "Doctor: ${proposal.doctorName ?: "Doctor"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!proposal.hospitalName.isNullOrBlank()) {
                        Text(
                            text = "🏥 Location: ${proposal.hospitalName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = "📅 Date & Time: ${proposal.appointmentDate} at ${proposal.appointmentTime}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "🚗 Suggested departure alert: 45 min prior",
                        style = MaterialTheme.typography.bodySmall,
                        color = HealthTeal
                    )
                }
                IntentType.CREATE_CHECKUP -> {
                    Text(
                        text = "Checkup: ${proposal.checkupType ?: "General Checkup"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "📅 Date & Time: ${proposal.checkupDate} at ${proposal.checkupTime}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "🔔 Multi-lead alerts: 30d, 7d, 1d, 1h prior",
                        style = MaterialTheme.typography.bodySmall,
                        color = HealthTeal
                    )
                }
                else -> {}
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons: Confirm and Dismiss
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).testTag("proposal_dismiss_btn"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1.5f).testTag("proposal_confirm_btn"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HealthTeal),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Confirm & Set", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatBoldMarkdown(raw: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("\\*\\*(.+?)\\*\\*")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            append(raw.substring(cursor, match.range.first))
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(match.groupValues[1])
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}

private fun cleanForSpeech(raw: String): String {
    return raw
        .replace("**", "")
        .replace("`", "")
        .replace("•", ". ")
        .replace(Regex("[🚨🐍🔥💡⏰🏥⚡🌐📍🕐📞⭐]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
