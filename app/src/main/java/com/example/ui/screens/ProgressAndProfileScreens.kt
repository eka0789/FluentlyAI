package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOutUser
import com.example.data.model.CefrLevel
import com.example.data.model.CorrectionMode
import com.example.data.model.DailyActivity
import com.example.data.model.EnglishAccent
import com.example.data.model.PracticeSession
import com.example.data.model.UserProfile
import com.example.ui.components.CircularMetricRing
import com.example.ui.components.ScoreBadgePill
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MintCyan
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.FluentlyViewModel
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    profile: UserProfile,
    dailyActivity: List<DailyActivity>,
    sessions: List<PracticeSession>,
    vocabCount: Int,
    onUpdateConfidence: (Long) -> Unit,
    onTakeAssessment: () -> Unit
) {
    var confidenceSlider by remember(profile.confidenceScore) {
        mutableFloatStateOf(profile.confidenceScore.toFloat())
    }
    val cefr = CefrLevel.fromCode(profile.cefrLevel)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Progress & Analytics",
                subtitle = "Objective AI language assessment separated clearly from subjective confidence."
            )
        }

        // Objective CEFR & Core Metrics Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OBJECTIVE CEFR ESTIMATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintCyan
                            )
                            Text(
                                text = "${cefr.code} · ${cefr.label}",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = cefr.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CircularMetricRing(
                            progress = (profile.fluencyScore / 100f).coerceIn(0f, 1f),
                            centerLabel = "${profile.fluencyScore}%",
                            subtitle = "Fluency",
                            ringColor = ElectricIndigo,
                            size = 80.dp
                        )
                    }

                    SkillProgressBar("Fluency Trend", profile.fluencyScore.toInt(), ElectricIndigo)
                    SkillProgressBar("Grammar Performance", profile.grammarScore.toInt(), MintCyan)
                    SkillProgressBar("Est. Pronunciation Clarity", profile.pronunciationScore.toInt(), SoftViolet)

                    OutlinedButton(
                        onClick = onTakeAssessment,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.School, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Retake AI CEFR Level Assessment")
                    }
                }
            }
        }

        // KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScoreBadgePill("Speaking Min", "${profile.totalSpeakingMinutes}m", ElectricIndigo, Modifier.weight(1f))
                ScoreBadgePill("Daily Streak", "${profile.streakDays}d", WarmAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScoreBadgePill("Sessions", "${profile.totalSessions}", MintCyan, Modifier.weight(1f))
                ScoreBadgePill("Vocab Cards", "$vocabCount", SoftViolet, Modifier.weight(1f))
            }
        }

        // Weekly Activity Chart (Compose Canvas)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Weekly Speaking Activity (Minutes)", style = MaterialTheme.typography.titleMedium)
                    if (dailyActivity.isEmpty()) {
                        Text(
                            text = "Complete your first Voice Coach or Think-in-English session to plot your daily speaking trend here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val recentDays = dailyActivity.takeLast(7)
                        val maxMins = (recentDays.maxOfOrNull { it.speakingMinutes } ?: 0L).coerceAtLeast(10L)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val count = recentDays.size.coerceAtLeast(1)
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.45f).coerceAtMost(32.dp.toPx())
                            val brush = Brush.verticalGradient(listOf(MintCyan, ElectricIndigo))
                            recentDays.forEachIndexed { idx, day ->
                                val ratio = (day.speakingMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
                                val barHeight = size.height * 0.85f * ratio
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(x, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            recentDays.forEach { day ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${day.speakingMinutes}m", style = MaterialTheme.typography.labelSmall, color = MintCyan)
                                    Text(
                                        day.dateKey.takeLast(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subjective Speaking Confidence Check-In (Explicitly separated from objective CEFR!)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SUBJECTIVE SPEAKING CONFIDENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmAmber
                    )
                    Text(
                        text = "How confident do you feel speaking English spontaneously? (${confidenceSlider.roundToInt()}%)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = confidenceSlider,
                        onValueChange = { confidenceSlider = it },
                        onValueChangeFinished = { onUpdateConfidence(confidenceSlider.roundToInt().toLong()) },
                        valueRange = 0f..100f
                    )
                    Text(
                        text = "Tracked independently from your objective CEFR & grammar metrics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Actionable Recommendations
        item {
            val weakest = listOf(
                "Fluency" to profile.fluencyScore,
                "Grammar" to profile.grammarScore,
                "Pronunciation" to profile.pronunciationScore
            ).minByOrNull { it.second }?.first ?: "Fluency"

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MintCyan, modifier = Modifier.size(18.dp))
                        Text("Actionable Focus Recommendation", style = MaterialTheme.typography.titleSmall, color = MintCyan)
                    }
                    val tip = when (weakest) {
                        "Grammar" -> "Switch to Strict Correction mode during your next 5-minute Voice Coach chat and pay attention to verb tenses and articles (a / an / the)."
                        "Pronunciation" -> "Complete 2 drills in the Pronunciation Coach tab focusing on /θ/, /v/, and crisp final consonants (-ed / -s)."
                        else -> "Use Think in English · Visual Studio to describe generated scenes aloud for 45 seconds without pausing to translate."
                    }
                    Text(tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item { Text("Session History", style = MaterialTheme.typography.titleMedium) }
            itemsIndexed(
                sessions.take(8),
                key = { index, session -> session.id.ifBlank { "history_${index}_${session.title}" } }
            ) { _, session ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${session.mode} · ${session.durationMinutes} min · Fluency ${session.fluencyScore}% · Grammar ${session.grammarScore}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (session.summaryFeedback.isNotBlank()) {
                            Text(session.summaryFeedback, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillProgressBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$score%", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    }
}

@Composable
fun ProfileScreen(
    viewModel: FluentlyViewModel,
    profile: UserProfile
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val accent = EnglishAccent.fromCode(profile.preferredAccent)
    val correctionMode = CorrectionMode.fromCode(profile.correctionMode)
    var speedSlider by remember(profile.speakingSpeed) { mutableFloatStateOf(profile.speakingSpeed.toFloat()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Profile & Tutor Settings",
                subtitle = "Customize voice accents, correction strictness, themes & privacy."
            )
        }

        // User Account Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                    if (profile.email.isNotBlank()) {
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = ElectricIndigo.copy(alpha = 0.16f)) {
                            Text(
                                "CEFR ${profile.cefrLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricIndigo,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = WarmAmber.copy(alpha = 0.16f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = WarmAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${profile.streakDays} day streak", style = MaterialTheme.typography.labelSmall, color = WarmAmber)
                            }
                        }
                    }
                }
            }
        }

        // Tutor Preferences
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("AI Coach Preferences", style = MaterialTheme.typography.titleMedium)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("English Accent", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EnglishAccent.entries.forEach { acc ->
                                FilterChip(
                                    selected = accent == acc,
                                    onClick = { viewModel.updatePreference(mapOf("preferredAccent" to acc.code)) },
                                    label = { Text(acc.shortLabel) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Grammar Correction Mode", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CorrectionMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = correctionMode == mode,
                                    onClick = { viewModel.updatePreference(mapOf("correctionMode" to mode.code)) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text(correctionMode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Column {
                        Text(
                            text = "Tutor Speaking Speed: ${"%.2f".format(speedSlider)}x",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = speedSlider,
                            onValueChange = { speedSlider = it },
                            onValueChangeFinished = {
                                viewModel.updatePreference(mapOf("speakingSpeed" to speedSlider.toDouble()))
                            },
                            valueRange = 0.7f..1.3f
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Daily Speaking Goal", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5L, 10L, 15L, 30L).forEach { mins ->
                                FilterChip(
                                    selected = profile.dailyGoalMinutes == mins,
                                    onClick = { viewModel.updatePreference(mapOf("dailyGoalMinutes" to mins)) },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Translate, null, tint = MintCyan)
                            Column {
                                Text("Indonesian Explanations", style = MaterialTheme.typography.titleSmall)
                                Text("Explain tricky nuances in Bahasa Indonesia", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = profile.indonesianHelpEnabled,
                            onCheckedChange = { viewModel.updatePreference(mapOf("indonesianHelpEnabled" to it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.DarkMode, null, tint = SoftViolet)
                            Column {
                                Text("Dark Navy SaaS Theme", style = MaterialTheme.typography.titleSmall)
                                Text("Switch between Dark & Light mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = profile.darkThemeEnabled,
                            onCheckedChange = { viewModel.updatePreference(mapOf("darkThemeEnabled" to it)) },
                            modifier = Modifier.testTag("dark_theme_switch")
                        )
                    }
                }
            }
        }

        // Plans Overview (Free / Premium / Business)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = WarmAmber)
                        Text("Fluently AI Plans", style = MaterialTheme.typography.titleMedium)
                    }
                    PlanTierRow("Free (Active)", "Daily voice coaching, instant 3-version grammar, SRS vocabulary & CEFR tracking", MintCyan)
                    PlanTierRow("Premium", "Extended voice hours, 4K Studio Pro scenes, all accents & advanced interview tracks", ElectricIndigo)
                    PlanTierRow("Business & Education", "Teacher dashboard, cohort analytics & custom corporate English programs", SoftViolet)
                }
            }
        }

        // Audio Privacy & Security Notice
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = MintCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Privacy First: Voice speech is transcribed locally via Android SpeechRecognizer. Raw audio recordings are never stored on our servers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Sign Out Button (NonCancellable CredentialManager + Firebase Auth teardown)
        item {
            Button(
                onClick = {
                    viewModel.speechController.stopSpeaking()
                    viewModel.speechController.stopListening()
                    signOutUser(credentialManager = credentialManager, scope = scope)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralRose.copy(alpha = 0.18f),
                    contentColor = CoralRose
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PlanTierRow(title: String, desc: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
