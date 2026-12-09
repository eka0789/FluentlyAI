package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.catalog.FluentlyCatalog
import com.example.data.model.CefrLevel
import com.example.data.model.SuggestedVocab
import com.example.data.model.UserProfile
import com.example.data.model.VocabularyItem
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBannerCard
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MintCyan
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.FluentlyViewModel

enum class LearnSubTab(val label: String) {
    EXPRESSIONS("Native Expressions"),
    VOCAB("Vocabulary SRS"),
    LISTENING("Listening Lab"),
    CEFR("CEFR Path & Test")
}

@Composable
fun LearnHubScreen(
    viewModel: FluentlyViewModel,
    profile: UserProfile,
    vocabState: DataUiState<List<VocabularyItem>>,
    selectedSubTab: LearnSubTab,
    onSelectSubTab: (LearnSubTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LearnSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedSubTab == tab,
                    onClick = { onSelectSubTab(tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("learn_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedSubTab) {
            LearnSubTab.EXPRESSIONS -> NativeExpressionsContent(viewModel = viewModel)
            LearnSubTab.VOCAB -> VocabularySrsContent(viewModel = viewModel, vocabState = vocabState)
            LearnSubTab.LISTENING -> ListeningTrainerContent(viewModel = viewModel)
            LearnSubTab.CEFR -> CefrRoadmapAndAssessmentContent(viewModel = viewModel, profile = profile)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NativeExpressionsContent(viewModel: FluentlyViewModel) {
    val categories = remember { listOf("All") + FluentlyCatalog.nativeExpressions.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") FluentlyCatalog.nativeExpressions
        else FluentlyCatalog.nativeExpressions.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Native Expression Trainer",
                subtitle = "Upgrade stiff textbook phrases into natural everyday English with Indonesian guidance."
            )
        }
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
        itemsIndexed(filtered, key = { index, exp -> exp.id.ifBlank { "exp_${index}_${exp.naturalPhrase}" } }) { _, exp ->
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
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElectricIndigo.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${exp.category} · ${exp.formality}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricIndigo,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row {
                            IconButton(onClick = { viewModel.speakText(exp.naturalPhrase) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear expression", tint = MintCyan)
                            }
                            IconButton(
                                onClick = {
                                    viewModel.saveSuggestedVocabulary(
                                        SuggestedVocab(
                                            word = exp.naturalPhrase,
                                            meaningEn = exp.whenToUse,
                                            meaningId = exp.meaningId,
                                            exampleSentence = exp.exampleDialogue.replace("\n", " "),
                                            ipa = exp.pronunciationGuide,
                                            synonyms = exp.alternatives,
                                            cefrLevel = "B1"
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save expression", tint = SoftViolet)
                            }
                        }
                    }

                    Text(
                        text = "Textbook: \"${exp.textbookPhrase}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralRose
                    )
                    Text(
                        text = "\"${exp.naturalPhrase}\"",
                        style = MaterialTheme.typography.titleLarge,
                        color = MintCyan
                    )
                    Text(
                        text = "Arti (ID): ${exp.meaningId}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "When to use: ${exp.whenToUse}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = exp.pronunciationGuide,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftViolet
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = exp.exampleDialogue,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        exp.alternatives.forEach { alt ->
                            AssistChip(
                                onClick = { viewModel.speakText(alt) },
                                label = { Text(alt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VocabularySrsContent(
    viewModel: FluentlyViewModel,
    vocabState: DataUiState<List<VocabularyItem>>
) {
    val isGeneratingPack by viewModel.isGeneratingVocabPack.collectAsStateWithLifecycle()
    var statusFilter by remember { mutableStateOf("ALL") }
    var flashcardIndex by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }

    val topics = listOf("Software Engineering", "Job Interviews", "Everyday Small Talk", "Travel & Dining", "Business Meetings")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "AI Vocabulary Builder (SRS)",
                subtitle = "Cloud-synced flashcards & spaced repetition from your conversations."
            )
        }

        // AI Pack Generator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Generate AI Vocabulary Pack", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topics.forEach { topic ->
                            AssistChip(
                                onClick = { viewModel.generateAndSaveVocabPack(topic) },
                                enabled = !isGeneratingPack,
                                label = { Text("+ $topic") },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(14.dp)) }
                            )
                        }
                    }
                    if (isGeneratingPack) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Generating personalized expressions via Gemini...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        when (vocabState) {
            is DataUiState.Loading -> {
                item { CircularProgressIndicator() }
            }
            is DataUiState.Error -> {
                item { StatusBannerCard(text = vocabState.message, isError = true) }
            }
            is DataUiState.Success -> {
                val allItems = vocabState.data
                val filtered = if (statusFilter == "ALL") allItems else allItems.filter { it.status == statusFilter }

                // Interactive Flashcard Review Deck
                if (allItems.isNotEmpty()) {
                    val safeIdx = Math.floorMod(flashcardIndex, allItems.size)
                    val cardItem = allItems[safeIdx]
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { flipped = !flipped }
                                .testTag("srs_flashcard"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "FLASHCARD ${safeIdx + 1}/${allItems.size} · ${cardItem.cefrLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    IconButton(onClick = { viewModel.speakText(cardItem.word) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak word")
                                    }
                                }
                                Text(
                                    text = cardItem.word,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (cardItem.ipa.isNotBlank()) {
                                    Text(cardItem.ipa, style = MaterialTheme.typography.labelSmall)
                                }
                                if (!flipped) {
                                    Text(
                                        text = "Tap card to reveal Indonesian meaning & natural example",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    )
                                } else {
                                    Text("ID: ${cardItem.meaningId}", style = MaterialTheme.typography.titleSmall)
                                    Text("EN: ${cardItem.meaningEn}", style = MaterialTheme.typography.bodySmall)
                                    Text("\"${cardItem.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.reviewVocabularyCard(cardItem, rememberedWell = false)
                                                flipped = false
                                                flashcardIndex++
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Review Again") }
                                        Button(
                                            onClick = {
                                                viewModel.reviewVocabularyCard(cardItem, rememberedWell = true)
                                                flipped = false
                                                flashcardIndex++
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Got It!") }
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL", "NEW", "LEARNING", "MASTERED").forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No vocabulary cards here yet! Tap any topic chip above to generate an AI pack, or save phrases directly during Voice Conversations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(filtered, key = { index, item -> item.id.ifBlank { "vocab_${index}_${item.word}" } }) { _, item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.word, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${item.cefrLevel} · ${item.status} · Reviewed ${item.reviewCount}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MintCyan
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.speakText(item.word) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear ${item.word}")
                                        }
                                        IconButton(onClick = { viewModel.deleteVocabularyCard(item.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.word}", tint = CoralRose)
                                        }
                                    }
                                }
                                Text("ID: ${item.meaningId}", style = MaterialTheme.typography.bodySmall)
                                Text("\"${item.exampleSentence}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningTrainerContent(viewModel: FluentlyViewModel) {
    val state by viewModel.listeningState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.speechController.isSpeaking.collectAsStateWithLifecycle()
    val topics = listOf("Coffee Shop Catch-Up", "Remote Tech Standup", "Airport Gate Change", "Job Offer Negotiation", "Podcast Interview")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "AI Listening Trainer",
                subtitle = "Practice real-speed comprehension, dictation & transcript comparison."
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topics.forEach { topic ->
                    FilterChip(
                        selected = state.selectedTopic == topic,
                        onClick = { viewModel.generateListeningExercise(topic) },
                        label = { Text(topic) }
                    )
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.generateListeningExercise(state.selectedTopic) },
                enabled = !state.isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("generate_listening_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Creating Listening Clip...")
                } else {
                    Icon(Icons.Rounded.Headphones, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate New Listening Exercise")
                }
            }
        }

        state.errorMessage?.let { err ->
            item { StatusBannerCard(text = err, isError = true) }
        }

        state.exercise?.let { ex ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(ex.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${ex.accent.label} · CEFR ${ex.cefrLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintCyan
                        )

                        // Speed Selector (Slow 0.7x, Normal 1.0x, Natural Fast 1.2x)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.7f to "Slow 0.7x", 1.0f to "Normal 1.0x", 1.2f to "Natural 1.2x").forEach { (spd, lbl) ->
                                FilterChip(
                                    selected = state.playbackSpeed == spd,
                                    onClick = { viewModel.updateListeningSpeed(spd) },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isSpeaking) viewModel.speechController.stopSpeaking()
                                    else viewModel.speakText(ex.script, speedOverride = state.playbackSpeed)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSpeaking) "Stop Audio" else "Play Audio")
                            }
                            OutlinedButton(
                                onClick = { viewModel.toggleListeningTranscript() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(if (state.showTranscript) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.showTranscript) "Hide Script" else "Transcript")
                            }
                        }

                        if (state.showTranscript) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = ex.script,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Dictation Box
                        OutlinedTextField(
                            value = state.dictationText,
                            onValueChange = { viewModel.updateListeningDictation(it) },
                            label = { Text("Dictation practice: type key phrases you heard") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Comprehension Question
                        Text("Comprehension Check", style = MaterialTheme.typography.titleSmall, color = SoftViolet)
                        Text(ex.comprehensionQuestion, style = MaterialTheme.typography.bodyMedium)

                        ex.options.forEachIndexed { idx, opt ->
                            val picked = state.selectedOptionIndex == idx
                            val answered = state.selectedOptionIndex != null
                            val isCorrect = idx == ex.correctOptionIndex
                            val borderColor = when {
                                answered && isCorrect -> MintCyan
                                picked && !isCorrect -> CoralRose
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                onClick = { viewModel.selectListeningOption(idx) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (answered && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, "Correct answer", tint = MintCyan, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CefrRoadmapAndAssessmentContent(
    viewModel: FluentlyViewModel,
    profile: UserProfile
) {
    val state by viewModel.assessmentState.collectAsStateWithLifecycle()
    val currentLevel = CefrLevel.fromCode(profile.cefrLevel)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "CEFR Learning Roadmap",
                subtitle = "Advancement is based on demonstrated English performance—not streaks alone."
            )
        }

        // Visual CEFR Ladder
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CefrLevel.entries.forEach { level ->
                        val isCurrent = level == currentLevel
                        val isUnlocked = level.ordinal <= currentLevel.ordinal
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) ElectricIndigo.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (isCurrent) BorderStroke(1.5.dp, ElectricIndigo) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${level.code} · ${level.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) ElectricIndigo else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = level.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isCurrent) {
                                    Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = MintCyan, fontWeight = FontWeight.Bold)
                                } else if (isUnlocked) {
                                    Icon(Icons.Rounded.CheckCircle, "Achieved", tint = MintCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive AI CEFR Assessment
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.School, null, tint = SoftViolet)
                        Text("AI English Level Assessment", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Answer all 3 prompts naturally in English. Gemini will objectively estimate your CEFR level and update your roadmap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FluentlyCatalog.assessmentQuestions.forEachIndexed { idx, question ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${idx + 1}. $question", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = state.answers.getOrElse(idx) { "" },
                                onValueChange = { viewModel.updateAssessmentAnswer(idx, it) },
                                placeholder = { Text("Write 2–4 natural sentences in English...") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    state.errorMessage?.let { StatusBannerCard(text = it, isError = true) }

                    Button(
                        onClick = { viewModel.submitCefrAssessment() },
                        enabled = !state.isEvaluating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_cefr_assessment_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo)
                    ) {
                        if (state.isEvaluating) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Evaluating CEFR Proficiency...")
                        } else {
                            Text("Evaluate My CEFR Level")
                        }
                    }

                    state.result?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MintCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MintCyan.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Estimated Level: ${res.estimatedCefr.code} (${res.estimatedCefr.label})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MintCyan
                                )
                                Text(
                                    text = "Fluency ${res.fluencyScore}% · Grammar ${res.grammarScore}% · Vocabulary ${res.vocabularyScore}%",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text("Strengths: ${res.strengths.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                                Text("Focus Next: ${res.focusAreas.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                                Text("Recommended Goal: ${res.recommendedGoal}", style = MaterialTheme.typography.bodySmall, color = WarmAmber)
                            }
                        }
                    }
                }
            }
        }
    }
}
