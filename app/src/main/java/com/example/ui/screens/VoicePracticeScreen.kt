package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.catalog.FluentlyCatalog
import com.example.data.model.CorrectionMode
import com.example.data.model.EnglishAccent
import com.example.data.model.Scenario
import com.example.data.model.SuggestedVocab
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedVoiceWaveform
import com.example.ui.components.GrammarComparisonCard
import com.example.ui.components.PronunciationFeedbackCard
import com.example.ui.components.StatusBannerCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MintCyan
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.ChatBubbleItem
import com.example.ui.viewmodel.FluentlyViewModel

enum class PracticeSubTab(val label: String) {
    VOICE("Voice Coach"),
    SCENARIOS("Scenarios"),
    THINK_STUDIO("Think & Visual"),
    PRONUNCIATION("Pronunciation")
}

@Composable
fun PracticeHubScreen(
    viewModel: FluentlyViewModel,
    profile: UserProfile,
    selectedSubTab: PracticeSubTab,
    onSelectSubTab: (PracticeSubTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal sub-mode selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PracticeSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedSubTab == tab,
                    onClick = { onSelectSubTab(tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("practice_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedSubTab) {
            PracticeSubTab.VOICE -> VoiceConversationContent(viewModel = viewModel, profile = profile)
            PracticeSubTab.SCENARIOS -> ScenariosSelectionContent(
                onLaunchScenario = { scenario ->
                    viewModel.startNewVoiceSession(scenario)
                    onSelectSubTab(PracticeSubTab.VOICE)
                }
            )
            PracticeSubTab.THINK_STUDIO -> ThinkInEnglishStudioScreen(viewModel = viewModel, profile = profile)
            PracticeSubTab.PRONUNCIATION -> PronunciationCoachScreen(viewModel = viewModel, profile = profile)
        }
    }
}

@Composable
private fun VoiceConversationContent(
    viewModel: FluentlyViewModel,
    profile: UserProfile
) {
    val context = LocalContext.current
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val isListening by viewModel.speechController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.speechController.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.speechController.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechController.micRmsLevel.collectAsStateWithLifecycle()
    val speechError by viewModel.speechController.speechError.collectAsStateWithLifecycle()

    var typedInput by remember { mutableStateOf("") }
    var micPermissionDenied by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val accent = EnglishAccent.fromCode(profile.preferredAccent)
    val correctionMode = CorrectionMode.fromCode(profile.correctionMode)

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.sendVoiceMessage(spoken)
            }
        } else {
            micPermissionDenied = true
        }
    }

    fun triggerVoiceCapture() {
        if (isListening) {
            viewModel.speechController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionDenied = false
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.sendVoiceMessage(spoken)
            }
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceState.messages.size) {
        if (voiceState.messages.isNotEmpty()) {
            listState.animateScrollToItem(voiceState.messages.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.speechController.stopListening()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Controls Bar (Accent, Correction Mode, Save & Reset)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = {
                    val next = when (accent) {
                        EnglishAccent.US -> EnglishAccent.UK
                        EnglishAccent.UK -> EnglishAccent.AU
                        EnglishAccent.AU -> EnglishAccent.US
                    }
                    viewModel.updatePreference(mapOf("preferredAccent" to next.code))
                },
                label = { Text("Accent: ${accent.shortLabel}") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {
                    val next = if (correctionMode == CorrectionMode.GENTLE) CorrectionMode.STRICT else CorrectionMode.GENTLE
                    viewModel.updatePreference(mapOf("correctionMode" to next.code))
                },
                label = { Text("Mode: ${correctionMode.label}") },
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { viewModel.toggleHintVisibility() },
                label = { Text(if (voiceState.showHint) "Hide Hint" else "Hint") },
                leadingIcon = { Icon(Icons.Rounded.Lightbulb, null, Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { viewModel.completeAndSaveVoiceSession() },
                enabled = !voiceState.isSavingSession,
                label = { Text(if (voiceState.isSavingSession) "Saving..." else "Save Session") },
                leadingIcon = { Icon(Icons.Rounded.Save, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("save_voice_session_chip")
            )
            AssistChip(
                onClick = { viewModel.startNewVoiceSession(null) },
                label = { Text("New Chat") },
                leadingIcon = { Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp)) }
            )
        }

        // Active Scenario Banner
        voiceState.activeScenario?.let { sc ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = ElectricIndigo.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "SCENARIO · ${sc.title} (${sc.cefrLevel.code})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricIndigo
                    )
                    Text(
                        text = "Goal: ${sc.userGoal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        AnimatedVisibility(visible = voiceState.showHint && voiceState.latestHint.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = WarmAmber.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "Coach Hint: ${voiceState.latestHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmAmber,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Conversation Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(voiceState.messages, key = { it.id }) { bubble ->
                ConversationTurnCard(
                    bubble = bubble,
                    onReplay = { viewModel.speakText(it) },
                    onSaveVocab = { viewModel.saveSuggestedVocabulary(it) }
                )
            }

            if (voiceState.isGeneratingReply) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Fluently AI is analyzing your English & preparing a natural reply...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            voiceState.sessionSavedNotice?.let { notice ->
                item { StatusBannerCard(text = notice, isError = false) }
            }
            voiceState.errorMessage?.let { err ->
                item { StatusBannerCard(text = err, isError = true) }
            }
            speechError?.let { err ->
                item { StatusBannerCard(text = err, isError = true) }
            }
            if (micPermissionDenied) {
                item {
                    StatusBannerCard(
                        text = "Microphone permission denied. You can still practice by typing your responses below.",
                        isError = true
                    )
                }
            }
        }

        // Bottom Voice Waveform & Mic Interaction Dock
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Waveform + Status / Interrupt
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVoiceWaveform(
                        isActive = isListening || isSpeaking,
                        rmsLevel = if (isListening) rmsLevel else 0.55f,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSpeaking) {
                        Surface(
                            onClick = { viewModel.speechController.stopSpeaking() },
                            shape = RoundedCornerShape(12.dp),
                            color = CoralRose.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Stop, "Stop tutor speaking", tint = CoralRose, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Interrupt", style = MaterialTheme.typography.labelSmall, color = CoralRose)
                            }
                        }
                    }
                }

                if (partialTranscript.isNotBlank()) {
                    Text(
                        text = "Live: \"$partialTranscript\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintCyan
                    )
                }

                // Mic + Text Fallback Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { triggerVoiceCapture() },
                        shape = CircleShape,
                        color = if (isListening) CoralRose else ElectricIndigo,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("voice_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (isListening) "Stop listening" else "Start speaking",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = {
                            Text(
                                text = if (isListening) "Listening..." else "Speak or type in English...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_text_input")
                    )

                    IconButton(
                        onClick = {
                            if (typedInput.isNotBlank()) {
                                viewModel.sendVoiceMessage(typedInput)
                                typedInput = ""
                            }
                        },
                        enabled = typedInput.isNotBlank() && !voiceState.isGeneratingReply,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("voice_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send English message",
                            tint = if (typedInput.isNotBlank()) ElectricIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConversationTurnCard(
    bubble: ChatBubbleItem,
    onReplay: (String) -> Unit,
    onSaveVocab: (SuggestedVocab) -> Unit
) {
    var showAnalysis by remember(bubble.id) { mutableStateOf(true) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (bubble.isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (bubble.isUser) {
            Surface(
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                color = ElectricIndigo,
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (bubble.grammarFeedback != null || bubble.pronunciationEstimate != null) {
                TextButton(
                    onClick = { showAnalysis = !showAnalysis },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (showAnalysis) "Hide Instant Feedback" else "Show Grammar & Pronunciation Feedback",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                AnimatedVisibility(visible = showAnalysis) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bubble.grammarFeedback?.let { GrammarComparisonCard(feedback = it) }
                        bubble.pronunciationEstimate?.let {
                            PronunciationFeedbackCard(estimate = it, onSpeakPhrase = onReplay)
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(0.94f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_tutor_avatar_1796340484778),
                    contentDescription = "Fluently AI Tutor",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = bubble.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { onReplay(bubble.text) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Replay AI response",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Replay",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (bubble.suggestedVocab.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            bubble.suggestedVocab.forEach { vocab ->
                                var saved by remember(vocab.word) { mutableStateOf(false) }
                                AssistChip(
                                    onClick = {
                                        if (!saved) {
                                            saved = true
                                            onSaveVocab(vocab)
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (saved) "Saved: ${vocab.word}" else "+ Save \"${vocab.word}\"",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Save vocabulary",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScenariosSelectionContent(
    onLaunchScenario: (Scenario) -> Unit
) {
    val categories = listOf("All", "Social", "Everyday", "Travel", "Career", "Tech", "Business")
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") FluentlyCatalog.scenarios
        else FluentlyCatalog.scenarios.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { scenario ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = scenario.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElectricIndigo.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${scenario.category} · ${scenario.cefrLevel.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricIndigo,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "AI Partner: ${scenario.aiRole}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftViolet
                    )
                    Text(
                        text = scenario.userGoal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        scenario.keyVocabulary.forEach { phrase ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = phrase,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onLaunchScenario(scenario) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_scenario_${scenario.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start Roleplay")
                    }
                }
            }
        }
    }
}
