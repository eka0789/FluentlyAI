package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.catalog.FluentlyCatalog
import com.example.data.model.EnglishAccent
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageQualityModel
import com.example.data.model.ImageSizeOption
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedVoiceWaveform
import com.example.ui.components.GrammarComparisonCard
import com.example.ui.components.PronunciationFeedbackCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBannerCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MintCyan
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.FluentlyViewModel
import com.example.ui.viewmodel.ImageGenUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThinkInEnglishStudioScreen(
    viewModel: FluentlyViewModel,
    profile: UserProfile
) {
    val context = LocalContext.current
    val state by viewModel.thinkState.collectAsStateWithLifecycle()
    val isListening by viewModel.speechController.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechController.micRmsLevel.collectAsStateWithLifecycle()
    val accent = EnglishAccent.fromCode(profile.preferredAccent)

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.appendThinkUserResponse(spoken)
            }
        }
    }

    fun toggleThinkMic() {
        if (isListening) {
            viewModel.speechController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.appendThinkUserResponse(spoken)
            }
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.speechController.stopListening()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Think in English · Visual Studio",
                subtitle = "Generate custom AI scenes and describe them spontaneously in English without translating from Indonesian."
            )
        }

        // Exercise Prompt Presets
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FluentlyCatalog.thinkPrompts.forEach { prompt ->
                    FilterChip(
                        selected = state.selectedPrompt.id == prompt.id,
                        onClick = { viewModel.selectThinkPrompt(prompt) },
                        label = { Text("${prompt.title} (${prompt.cefrLevel.code})") }
                    )
                }
            }
        }

        // Visual Scene Generator Controls (Model + Size 1K/2K/4K + 8 Aspect Ratios)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Image, null, tint = ElectricIndigo, modifier = Modifier.size(20.dp))
                        Text(
                            text = "AI Scene Image Generator",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    // Model Quality Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Image Model",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageQualityModel.entries.forEach { model ->
                                FilterChip(
                                    selected = state.selectedModel == model,
                                    onClick = { viewModel.selectImageModel(model) },
                                    label = { Text(model.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("image_model_${model.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = "${state.selectedModel.description} (${state.selectedModel.modelId})",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftViolet
                        )
                    }

                    // Resolution Size Selector (1K, 2K, 4K)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.HighQuality, null, tint = MintCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Output Resolution",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageSizeOption.entries.forEach { size ->
                                FilterChip(
                                    selected = state.selectedSize == size,
                                    onClick = { viewModel.selectImageSize(size) },
                                    label = { Text(size.label) },
                                    modifier = Modifier.testTag("image_size_${size.label.lowercase()}")
                                )
                            }
                        }
                    }

                    // Aspect Ratio Selector (All 8 Required Ratios)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AspectRatio, null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Aspect Ratio",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ImageAspectOption.entries.forEach { ratio ->
                                FilterChip(
                                    selected = state.selectedAspect == ratio,
                                    onClick = { viewModel.selectImageAspect(ratio) },
                                    label = { Text(ratio.label) },
                                    modifier = Modifier.testTag("image_aspect_${ratio.label.replace(":", "_")}")
                                )
                            }
                        }
                    }

                    // Scene Prompt Input
                    OutlinedTextField(
                        value = state.customScenePrompt,
                        onValueChange = { viewModel.updateThinkScenePrompt(it) },
                        label = { Text("Scene prompt to visualize & describe") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("think_scene_prompt_input")
                    )

                    Button(
                        onClick = { viewModel.generateThinkSceneImage() },
                        enabled = state.imageState !is ImageGenUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_scene_image_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (state.imageState is ImageGenUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Generating Scene (${state.selectedSize.label} · ${state.selectedAspect.label})...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Practice Scene (${state.selectedSize.label} · ${state.selectedAspect.label})")
                        }
                    }

                    // Image Preview / Loading / Error State (Strict Mock Ban)
                    when (val imgState = state.imageState) {
                        is ImageGenUiState.Idle -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Tap 'Generate Practice Scene' to synthesize an image with ${state.selectedModel.label} at ${state.selectedSize.label} (${state.selectedAspect.label}), then describe it out loud in English!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        is ImageGenUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = ElectricIndigo)
                                    Text(
                                        text = "Synthesizing ${state.selectedSize.label} (${state.selectedAspect.label}) scene...",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "High-resolution Gemini image generation may take 30–60s.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is ImageGenUiState.Success -> {
                            val clampedAspect = state.selectedAspect.ratioFloat.coerceIn(0.6f, 2.35f)
                            Image(
                                bitmap = imgState.bitmap.asImageBitmap(),
                                contentDescription = "AI-generated English speaking practice scene",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(clampedAspect)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .testTag("generated_scene_image")
                            )
                        }

                        is ImageGenUiState.Error -> {
                            StatusBannerCard(text = imgState.message, isError = true)
                        }
                    }
                }
            }
        }

        // Think-in-English Spontaneous Response Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${state.selectedPrompt.category}: ${state.selectedPrompt.title}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = state.selectedPrompt.instruction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isListening) {
                        AnimatedVoiceWaveform(
                            isActive = true,
                            rmsLevel = rmsLevel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = state.userResponseText,
                        onValueChange = { viewModel.updateThinkUserResponse(it) },
                        label = { Text("Speak or write directly in English...") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("think_response_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { toggleThinkMic() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("think_mic_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "Dictate English description",
                                tint = if (isListening) CoralRose else ElectricIndigo
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isListening) "Stop Mic" else "Speak Aloud")
                        }

                        Button(
                            onClick = { viewModel.submitThinkInEnglishResponse() },
                            enabled = state.userResponseText.isNotBlank() && !state.isEvaluating,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("think_evaluate_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isEvaluating) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Coach Me")
                            }
                        }
                    }

                    state.evaluationError?.let { err ->
                        StatusBannerCard(text = err, isError = true)
                    }
                }
            }
        }

        // Multimodal Evaluation Feedback
        state.evaluationResult?.let { result ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Coach Feedback", style = MaterialTheme.typography.titleMedium, color = MintCyan)
                            AssistChip(
                                onClick = { viewModel.speakText(result.tutorReply) },
                                label = { Text("Listen") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp)) }
                            )
                        }
                        Text(result.tutorReply, style = MaterialTheme.typography.bodyMedium)
                        GrammarComparisonCard(feedback = result.grammarFeedback)
                        PronunciationFeedbackCard(
                            estimate = result.pronunciationEstimate,
                            onSpeakPhrase = { viewModel.speakText(it) }
                        )
                        if (result.suggestedVocab.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                result.suggestedVocab.forEach { vocab ->
                                    AssistChip(
                                        onClick = { viewModel.saveSuggestedVocabulary(vocab) },
                                        label = { Text("+ Save \"${vocab.word}\"") },
                                        leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(14.dp)) }
                                    )
                                }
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
fun PronunciationCoachScreen(
    viewModel: FluentlyViewModel,
    profile: UserProfile
) {
    val context = LocalContext.current
    val state by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val isListening by viewModel.speechController.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechController.micRmsLevel.collectAsStateWithLifecycle()
    val accent = EnglishAccent.fromCode(profile.preferredAccent)

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.evaluatePronunciationAttempt(spoken)
            }
        }
    }

    fun startPronunciationCapture() {
        if (isListening) {
            viewModel.speechController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.speechController.startListening(accent) { spoken ->
                viewModel.evaluatePronunciationAttempt(spoken)
            }
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.speechController.stopListening()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Pronunciation Coach (${accent.label})",
                subtitle = "Targeted drills for stress, rhythm, connected speech & Indonesian learner challenges."
            )
        }

        // Accent Switcher (American vs British vs Australian)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnglishAccent.entries.forEach { acc ->
                    FilterChip(
                        selected = accent == acc,
                        onClick = { viewModel.updatePreference(mapOf("preferredAccent" to acc.code)) },
                        label = { Text(acc.label) }
                    )
                }
            }
        }

        // Drill Picker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FluentlyCatalog.pronunciationDrills.forEach { drill ->
                    FilterChip(
                        selected = state.selectedDrill.id == drill.id,
                        onClick = { viewModel.selectPronunciationDrill(drill) },
                        label = { Text(drill.title) }
                    )
                }
            }
        }

        // Active Drill Card
        item {
            val drill = state.selectedDrill
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MintCyan.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "FOCUS: ${drill.targetSound}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = "\"${drill.practiceSentence}\"",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = drill.phoneticBreakdown,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftViolet
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Coach Tip: ${drill.indonesianNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        drill.stressWords.forEach { w ->
                            AssistChip(
                                onClick = { viewModel.speakText(w.lowercase(Locale.US), speedOverride = 0.8f) },
                                label = { Text(w) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(14.dp)) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.speakText(drill.practiceSentence, speedOverride = 0.72f) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Slow (0.7x)")
                        }
                        OutlinedButton(
                            onClick = { viewModel.speakText(drill.practiceSentence, speedOverride = 1.0f) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Natural (${accent.shortLabel})")
                        }
                    }

                    if (isListening) {
                        AnimatedVoiceWaveform(
                            isActive = true,
                            rmsLevel = rmsLevel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { startPronunciationCapture() },
                        enabled = !state.isEvaluating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("pronunciation_record_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) CoralRose else ElectricIndigo
                        )
                    ) {
                        Icon(
                            if (isListening) Icons.Rounded.MicOff else Icons.Rounded.GraphicEq,
                            contentDescription = "Record pronunciation attempt",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isListening) "Listening — Tap to Stop" else "Speak & Get Estimated Coaching")
                    }

                    if (state.isEvaluating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Evaluating stress, rhythm & word accuracy...", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (state.capturedTranscript.isNotBlank()) {
                        Text(
                            text = "Captured Speech: \"${state.capturedTranscript}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmAmber
                        )
                    }

                    state.errorMessage?.let { StatusBannerCard(text = it, isError = true) }
                }
            }
        }

        state.result?.let { res ->
            item {
                PronunciationFeedbackCard(
                    estimate = res.pronunciationEstimate,
                    onSpeakPhrase = { viewModel.speakText(it) }
                )
            }
        }
    }
}
