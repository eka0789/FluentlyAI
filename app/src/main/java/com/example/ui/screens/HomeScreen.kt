package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyActivity
import com.example.data.model.PracticeSession
import com.example.data.model.UserProfile
import com.example.ui.components.CircularMetricRing
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintCyan
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.WarmAmber

@Composable
fun HomeScreen(
    profile: UserProfile,
    todayActivity: DailyActivity?,
    recentSessions: List<PracticeSession>,
    vocabCount: Int,
    onStartVoiceCoach: () -> Unit,
    onOpenThinkStudio: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenNativeExpressions: () -> Unit,
    onOpenVocab: () -> Unit,
    onOpenListening: () -> Unit
) {
    val todayMinutes = todayActivity?.speakingMinutes ?: 0L
    val goalMinutes = profile.dailyGoalMinutes.coerceAtLeast(5L)
    val goalProgress = (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting & Streak Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tutor_avatar_1796340484778),
                        contentDescription = "Fluently AI coach avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Text(
                            text = "Ready to speak, ${profile.displayName.substringBefore(" ")}?",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ElectricIndigo.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "CEFR ${profile.cefrLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricIndigo,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${profile.preferredAccent} Accent · ${profile.targetGoal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Daily streak",
                            tint = WarmAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${profile.streakDays}d",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmAmber
                        )
                    }
                }
            }
        }

        // Flagship Hero Voice Coach Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MidnightNavy),
                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_coach_1796340476088),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MidnightNavy.copy(alpha = 0.92f),
                                        MidnightNavy.copy(alpha = 0.68f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LIVE AI VOICE TUTOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintCyan
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Speak naturally.\nGet instant native polish.",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Daily goal: $todayMinutes / $goalMinutes min spoken today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            CircularMetricRing(
                                progress = goalProgress,
                                centerLabel = "${todayMinutes}m",
                                subtitle = "/ ${goalMinutes}m",
                                ringColor = MintCyan,
                                size = 76.dp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartVoiceCoach,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_start_voice_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricIndigo,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Talk Now", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onOpenThinkStudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_visual_studio_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scene Studio", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Snapshot Scores Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeMiniKpi(
                    label = "Fluency",
                    value = "${profile.fluencyScore}%",
                    accent = ElectricIndigo,
                    modifier = Modifier.weight(1f)
                )
                HomeMiniKpi(
                    label = "Grammar",
                    value = "${profile.grammarScore}%",
                    accent = MintCyan,
                    modifier = Modifier.weight(1f)
                )
                HomeMiniKpi(
                    label = "Saved Words",
                    value = "$vocabCount",
                    accent = SoftViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Personalized Learning Path
        item {
            SectionHeaderRow(
                title = "Today's Learning Path",
                subtitle = "Curated for CEFR ${profile.cefrLevel} · Speaking-first progression"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DailyPathActionCard(
                    icon = Icons.Rounded.RecordVoiceOver,
                    tint = ElectricIndigo,
                    title = "Real-Life Roleplay Scenarios",
                    subtitle = "12 adaptive simulations: job interviews, cafés, standups & travel",
                    badge = "12 Scenarios",
                    onClick = onOpenScenarios,
                    testTag = "home_card_scenarios"
                )
                DailyPathActionCard(
                    icon = Icons.Rounded.Psychology,
                    tint = SoftViolet,
                    title = "Think in English · Visual Scene Studio",
                    subtitle = "Generate AI scenes (1K–4K, 8 aspect ratios) & describe them aloud",
                    badge = "AI Studio",
                    onClick = onOpenThinkStudio,
                    testTag = "home_card_think_studio"
                )
                DailyPathActionCard(
                    icon = Icons.Rounded.GraphicEq,
                    tint = MintCyan,
                    title = "Pronunciation Coach",
                    subtitle = "Master /θ/, /v/, final consonants, word stress & connected speech",
                    badge = "US / UK",
                    onClick = onOpenPronunciation,
                    testTag = "home_card_pronunciation"
                )
                DailyPathActionCard(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = WarmAmber,
                    title = "Native Expression Trainer",
                    subtitle = "Swap textbook English for authentic native idioms with Indonesian notes",
                    badge = "Native Polish",
                    onClick = onOpenNativeExpressions,
                    testTag = "home_card_expressions"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactLearnTile(
                        icon = Icons.Rounded.Book,
                        tint = MintCyan,
                        title = "Vocabulary SRS",
                        subtitle = "$vocabCount saved cards",
                        onClick = onOpenVocab,
                        modifier = Modifier.weight(1f)
                    )
                    CompactLearnTile(
                        icon = Icons.Rounded.Headphones,
                        tint = ElectricIndigo,
                        title = "Listening Lab",
                        subtitle = "0.7x · 1.0x · 1.2x",
                        onClick = onOpenListening,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent Sessions
        item {
            SectionHeaderRow(
                title = "Recent Speaking Sessions",
                subtitle = if (recentSessions.isEmpty()) "Your saved sessions will appear here" else "${recentSessions.size} recent sessions synced"
            )
        }

        if (recentSessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = ElectricIndigo,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text("Start your first 2-minute session", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap 'Talk Now' above—Fluently AI will coach your grammar, natural phrasing, and rhythm automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                recentSessions.take(4),
                key = { index, session -> session.id.ifBlank { "session_${index}_${session.title}" } }
            ) { _, session ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${session.durationMinutes} min · ${session.accent} · Fluency ${session.fluencyScore}% · Grammar ${session.grammarScore}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MintCyan.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${session.fluencyScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MintCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMiniKpi(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DailyPathActionCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tint.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactLearnTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
