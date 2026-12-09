package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CefrLevel(val code: String, val label: String, val description: String) {
    A1("A1", "Beginner", "Everyday basics & simple introductions"),
    A2("A2", "Elementary", "Routine tasks & familiar topics"),
    B1("B1", "Intermediate", "Travel, work & clear personal opinions"),
    B2("B2", "Upper Intermediate", "Fluent professional & spontaneous discussions"),
    C1("C1", "Advanced", "Nuanced expression & executive communication"),
    C2("C2", "Proficiency", "Near-native precision, idioms & persuasion");

    companion object {
        fun fromCode(raw: String?): CefrLevel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: B1
    }
}

enum class EnglishAccent(val code: String, val label: String, val shortLabel: String) {
    US("US", "American English", "US"),
    UK("UK", "British English", "UK"),
    AU("AU", "Australian English", "AU");

    companion object {
        fun fromCode(raw: String?): EnglishAccent =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: US
    }
}

enum class CorrectionMode(val code: String, val label: String, val subtitle: String) {
    GENTLE("GENTLE", "Gentle", "Corrects key errors without breaking flow"),
    STRICT("STRICT", "Strict", "Analyzes every grammar & phrasing nuance");

    companion object {
        fun fromCode(raw: String?): CorrectionMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: GENTLE
    }
}

enum class PracticeMode(val code: String, val label: String) {
    VOICE_CHAT("VOICE_CHAT", "AI Voice Coach"),
    SCENARIO("SCENARIO", "Real-Life Scenario"),
    THINK_IN_ENGLISH("THINK_IN_ENGLISH", "Think in English"),
    PRONUNCIATION("PRONUNCIATION", "Pronunciation Coach"),
    LISTENING("LISTENING", "Listening Trainer"),
    ASSESSMENT("ASSESSMENT", "CEFR Assessment");

    companion object {
        fun fromCode(raw: String?): PracticeMode =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: VOICE_CHAT
    }
}

enum class VocabStatus(val code: String, val label: String) {
    NEW("NEW", "New"),
    LEARNING("LEARNING", "Learning"),
    MASTERED("MASTERED", "Mastered");

    companion object {
        fun fromCode(raw: String?): VocabStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: NEW
    }
}

enum class ImageQualityModel(val modelId: String, val label: String, val description: String) {
    FAST("gemini-nano-banana-2.1", "Nano Banana 2.1", "Fast general scene generation"),
    STUDIO_PRO("gemini-3-pro-image-preview", "Studio Pro", "High-fidelity studio quality (1K–4K)")
}

enum class ImageSizeOption(val label: String) {
    SIZE_1K("1K"),
    SIZE_2K("2K"),
    SIZE_4K("4K")
}

enum class ImageAspectOption(val label: String, val ratioFloat: Float) {
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_2_3("2:3", 2f / 3f),
    LANDSCAPE_3_2("3:2", 3f / 2f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    LANDSCAPE_4_3("4:3", 4f / 3f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    ULTRAWIDE_21_9("21:9", 21f / 9f)
}

// --- FIRESTORE DATA MODELS (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val email: String = "",
    val cefrLevel: String = "B1",
    val targetGoal: String = "Speak Naturally & Confidently",
    val preferredAccent: String = "US",
    val correctionMode: String = "GENTLE",
    val speakingSpeed: Double = 1.0,
    val indonesianHelpEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val dailyGoalMinutes: Long = 15L,
    val totalSpeakingMinutes: Long = 0L,
    val totalSessions: Long = 0L,
    val streakDays: Long = 0L,
    val confidenceScore: Long = 60L,
    val fluencyScore: Long = 65L,
    val grammarScore: Long = 65L,
    val pronunciationScore: Long = 65L,
    val lastPracticeDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticeSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = "VOICE_CHAT",
    val scenarioId: String = "",
    val accent: String = "US",
    val durationMinutes: Long = 1L,
    val turnCount: Long = 0L,
    val fluencyScore: Long = 70L,
    val grammarScore: Long = 70L,
    val pronunciationScore: Long = 70L,
    val summaryFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationTurn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val text: String = "",
    val correctedText: String = "",
    val naturalText: String = "",
    val grammarExplanation: String = "",
    val pronunciationTip: String = "",
    val estimatedPronunciationScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabularyItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val word: String = "",
    val meaningEn: String = "",
    val meaningId: String = "",
    val exampleSentence: String = "",
    val ipa: String = "",
    val synonyms: List<String> = emptyList(),
    val cefrLevel: String = "B1",
    val status: String = "NEW",
    val reviewCount: Long = 0L,
    val nextReviewEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val speakingMinutes: Long = 0L,
    val sessionsCompleted: Long = 0L,
    val vocabReviewed: Long = 0L,
    val fluencyScore: Long = 0L,
    val grammarScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- DOMAIN & AI COACHING MODELS ---

data class Scenario(
    val id: String,
    val title: String,
    val category: String,
    val cefrLevel: CefrLevel,
    val aiRole: String,
    val userGoal: String,
    val openingLine: String,
    val keyVocabulary: List<String>
)

data class NativeExpression(
    val id: String,
    val category: String,
    val textbookPhrase: String,
    val naturalPhrase: String,
    val meaningId: String,
    val whenToUse: String,
    val formality: String,
    val exampleDialogue: String,
    val pronunciationGuide: String,
    val alternatives: List<String>
)

data class PronunciationDrill(
    val id: String,
    val title: String,
    val targetSound: String,
    val indonesianNote: String,
    val practiceSentence: String,
    val phoneticBreakdown: String,
    val stressWords: List<String>
)

data class ThinkPrompt(
    val id: String,
    val category: String,
    val title: String,
    val instruction: String,
    val defaultScenePrompt: String,
    val cefrLevel: CefrLevel
)

data class SuggestedVocab(
    val word: String,
    val meaningEn: String,
    val meaningId: String,
    val exampleSentence: String,
    val ipa: String,
    val synonyms: List<String>,
    val cefrLevel: String
)

data class GrammarFeedback(
    val hasIssues: Boolean,
    val originalSentence: String,
    val correctedSentence: String,
    val naturalExpression: String,
    val explanation: String
)

data class PronunciationEstimate(
    val overallScore: Int,
    val stressAndRhythmTip: String,
    val clarityNote: String,
    val difficultWords: List<String>,
    val practicePhrase: String
)

data class TutorTurnResult(
    val tutorReply: String,
    val grammarFeedback: GrammarFeedback,
    val pronunciationEstimate: PronunciationEstimate,
    val fluencyScore: Int,
    val grammarScore: Int,
    val suggestedVocab: List<SuggestedVocab>,
    val coachingHint: String
)

data class ListeningExercise(
    val title: String,
    val accent: EnglishAccent,
    val cefrLevel: String,
    val script: String,
    val comprehensionQuestion: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val keyPhrases: List<String>
)

data class AssessmentResult(
    val estimatedCefr: CefrLevel,
    val fluencyScore: Int,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val strengths: List<String>,
    val focusAreas: List<String>,
    val recommendedGoal: String
)
