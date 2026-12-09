package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import com.example.data.model.AssessmentResult
import com.example.data.model.CefrLevel
import com.example.data.model.CorrectionMode
import com.example.data.model.EnglishAccent
import com.example.data.model.GrammarFeedback
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageQualityModel
import com.example.data.model.ImageSizeOption
import com.example.data.model.ListeningExercise
import com.example.data.model.PronunciationEstimate
import com.example.data.model.Scenario
import com.example.data.model.SuggestedVocab
import com.example.data.model.TutorTurnResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "FluentlyAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FluentlyAiService {

    // --- STRUCTURED SCHEMAS ---

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string("Useful English word or idiomatic phrase"),
            "meaningEn" to Schema.string("Clear concise English definition"),
            "meaningId" to Schema.string("Natural Indonesian explanation"),
            "exampleSentence" to Schema.string("Natural everyday example sentence"),
            "ipa" to Schema.string("IPA pronunciation guide"),
            "synonyms" to Schema.array(Schema.string(), "2 to 3 natural alternatives"),
            "cefrLevel" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2"))
        )
    )

    private val tutorTurnSchema = Schema.obj(
        properties = mapOf(
            "tutorReply" to Schema.string("Warm, natural native-speaker conversational reply asking at most one follow-up question"),
            "hasGrammarIssues" to Schema.boolean("True if the user's message has meaningful grammar or phrasing improvements"),
            "correctedSentence" to Schema.string("Grammatically accurate version of the user's sentence"),
            "naturalExpression" to Schema.string("Natural native-like way to say the same idea"),
            "grammarExplanation" to Schema.string("Concise explanation of why the original sounds unnatural (using Indonesian when requested)"),
            "pronunciationScore" to Schema.integer("Estimated clarity/phrasing coaching score from 40 to 100"),
            "stressAndRhythmTip" to Schema.string("Actionable word stress, rhythm, or connected-speech tip"),
            "clarityNote" to Schema.string("Estimated pronunciation feedback note tailored to this sentence"),
            "difficultWords" to Schema.array(Schema.string(), "Up to 3 tricky words from the user's sentence or reply"),
            "practicePhrase" to Schema.string("Short natural phrase to repeat aloud"),
            "fluencyScore" to Schema.integer("Estimated fluency score from 40 to 100"),
            "grammarScore" to Schema.integer("Estimated grammar accuracy score from 40 to 100"),
            "coachingHint" to Schema.string("Optional subtle hint for what the user could say next if stuck"),
            "suggestedVocab" to Schema.array(vocabSchema, "1 to 2 high-value native phrases from this exchange")
        )
    )

    private val listeningSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short engaging title"),
            "script" to Schema.string("Natural spoken English passage or short dialogue (45 to 80 words)"),
            "comprehensionQuestion" to Schema.string("One clear comprehension question about the passage"),
            "options" to Schema.array(Schema.string(), "Exactly 4 concise multiple-choice options"),
            "correctOptionIndex" to Schema.integer("Zero-based index (0 to 3) of the correct option"),
            "keyPhrases" to Schema.array(Schema.string(), "3 to 4 useful native expressions used in the script")
        )
    )

    private val assessmentSchema = Schema.obj(
        properties = mapOf(
            "estimatedCefr" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2")),
            "fluencyScore" to Schema.integer("Score from 0 to 100"),
            "grammarScore" to Schema.integer("Score from 0 to 100"),
            "vocabularyScore" to Schema.integer("Score from 0 to 100"),
            "strengths" to Schema.array(Schema.string(), "2 to 3 concrete demonstrated strengths"),
            "focusAreas" to Schema.array(Schema.string(), "2 to 3 actionable areas to practice next"),
            "recommendedGoal" to Schema.string("Short personalized learning goal")
        )
    )

    private val vocabPackSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(vocabSchema, "4 useful everyday English expressions")
        )
    )

    // --- LAZY MODEL FACTORIES (primary gemini-4-hydrogen LOW + fallback gemini-3.5-flash-lite MINIMAL) ---

    private fun structuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemText: String,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemText) }
    )

    private val tutorSystemPrompt = """
        You are Fluently AI, a friendly, patient, intelligent native English speaking coach.
        Speak naturally like a real person—not a stiff textbook.
        Rules:
        1. Speak primarily in natural conversational English.
        2. Ask at most ONE follow-up question per turn so the conversation flows naturally.
        3. Avoid excessive empty praise; give specific, encouraging, actionable feedback.
        4. Always provide 3 versions when analyzing the user's message: Original, Corrected, and Natural Native-like Expression.
        5. Watch for Indonesian-to-English literal translations (e.g., "very like", missing articles/tenses, "open the lamp") without stereotyping.
        6. Clearly frame pronunciation feedback as estimated coaching tips based on phrasing, stress, and rhythm.
        7. Never shame the user for mistakes.
    """.trimIndent()

    private val primaryTutorModel by lazy {
        structuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, tutorTurnSchema, tutorSystemPrompt, 4096)
    }
    private val fallbackTutorModel by lazy {
        structuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, tutorTurnSchema, tutorSystemPrompt, 4096)
    }

    private val primaryListeningModel by lazy {
        structuredModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            listeningSchema,
            "You create realistic spoken English listening exercises with authentic everyday phrasing.",
            4096
        )
    }
    private val fallbackListeningModel by lazy {
        structuredModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            listeningSchema,
            "You create realistic spoken English listening exercises with authentic everyday phrasing.",
            4096
        )
    }

    private val primaryAssessmentModel by lazy {
        structuredModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            assessmentSchema,
            "You are an expert CEFR English speaking assessor. Evaluate demonstrated proficiency objectively without inflating levels.",
            4096
        )
    }
    private val fallbackAssessmentModel by lazy {
        structuredModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            assessmentSchema,
            "You are an expert CEFR English speaking assessor. Evaluate demonstrated proficiency objectively without inflating levels.",
            4096
        )
    }

    private val primaryVocabModel by lazy {
        structuredModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            vocabPackSchema,
            "You curate high-frequency natural English expressions for Indonesian learners with accurate IPA and Indonesian meanings.",
            4096
        )
    }
    private val fallbackVocabModel by lazy {
        structuredModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            vocabPackSchema,
            "You curate high-frequency natural English expressions for Indonesian learners with accurate IPA and Indonesian meanings.",
            4096
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String {
        suspend fun collectStream(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            return sb.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback) }
    }

    // --- 1. AI VOICE TUTOR & REAL-LIFE SCENARIO TURN ---

    suspend fun sendVoiceTutorTurn(
        userUtterance: String,
        recentHistory: List<Pair<String, String>>,
        cefrLevel: CefrLevel,
        accent: EnglishAccent,
        correctionMode: CorrectionMode,
        indonesianHelp: Boolean,
        scenario: Scenario?
    ): TutorTurnResult {
        val historyContext = recentHistory.takeLast(8).joinToString("\n") { (role, text) ->
            "$role: $text"
        }
        val scenarioBlock = if (scenario != null) {
            """
            Active Roleplay Scenario: ${scenario.title}
            Your role: ${scenario.aiRole}
            User's goal: ${scenario.userGoal}
            Stay in character as ${scenario.aiRole}, keep the roleplay engaging, and provide a subtle coachingHint if the learner might be unsure what to say next.
            """.trimIndent()
        } else {
            "Mode: Free-flowing natural English speaking practice."
        }

        val prompt = content {
            text(
                """
                Learner CEFR Level: ${cefrLevel.code} (${cefrLevel.label})
                Preferred Accent Style: ${accent.label}
                Correction Mode: ${correctionMode.code} (${correctionMode.subtitle})
                Explanation Language Preference: ${if (indonesianHelp) "Include concise Indonesian explanation alongside English clarity" else "English explanations only"}
                $scenarioBlock

                Recent Conversation:
                ${historyContext.ifBlank { "(Start of conversation)" }}

                Learner's latest spoken/written turn:
                "$userUtterance"

                Respond naturally and return the structured JSON coaching analysis.
                """.trimIndent()
            )
        }

        val rawJson = streamJsonWithFallback(primaryTutorModel, fallbackTutorModel, prompt)
        return parseTutorTurnResult(rawJson, userUtterance)
    }

    // --- 2. THINK IN ENGLISH MULTIMODAL SCENE EVALUATION ---

    suspend fun evaluateThinkInEnglish(
        userDescription: String,
        promptTitle: String,
        instruction: String,
        sceneBitmap: Bitmap?,
        cefrLevel: CefrLevel,
        indonesianHelp: Boolean
    ): TutorTurnResult {
        val resizedBitmap = sceneBitmap?.let { scaleBitmapSafely(it, 768) }
        val prompt = content {
            if (resizedBitmap != null) {
                image(resizedBitmap)
            }
            text(
                """
                Think-in-English Exercise: $promptTitle
                Task: $instruction
                Learner CEFR: ${cefrLevel.code}
                Indonesian Explanation Enabled: $indonesianHelp

                Learner's spontaneous English response:
                "$userDescription"

                ${if (resizedBitmap != null) "Compare what the learner said against the attached scene image! Praise specific details they described well, suggest vivid native vocabulary for details they missed, and provide 3-version grammar polish + estimated pronunciation coaching." else "Evaluate how naturally the learner expressed ideas directly in English without mental translation from Indonesian."}
                """.trimIndent()
            )
        }
        val rawJson = streamJsonWithFallback(primaryTutorModel, fallbackTutorModel, prompt)
        return parseTutorTurnResult(rawJson, userDescription)
    }

    // --- 3. PRONUNCIATION DRILL COACHING ---

    suspend fun evaluatePronunciationDrill(
        targetSentence: String,
        spokenTranscript: String,
        targetSound: String,
        accent: EnglishAccent,
        indonesianHelp: Boolean
    ): TutorTurnResult {
        val prompt = content {
            text(
                """
                Pronunciation Practice Evaluation (Estimated Coaching Feedback from Speech Transcript).
                Target Accent: ${accent.label}
                Target Sound Focus: $targetSound
                Target Sentence: "$targetSentence"
                Captured Speech Transcript: "$spokenTranscript"
                Indonesian Help: $indonesianHelp

                Compare the captured transcript to the target sentence. Give honest, encouraging estimated pronunciation coaching (stress placement, rhythm, connected speech, and specific sound tips). Never claim lab-grade phoneme acoustic measurement; frame feedback as helpful estimated coaching.
                """.trimIndent()
            )
        }
        val rawJson = streamJsonWithFallback(primaryTutorModel, fallbackTutorModel, prompt)
        return parseTutorTurnResult(rawJson, spokenTranscript)
    }

    // --- 4. RUNTIME AI IMAGE GENERATION (Nano Banana 2.1 + Studio Pro 1K/2K/4K + 8 Aspect Ratios) ---

    suspend fun generateSceneImage(
        scenePrompt: String,
        qualityModel: ImageQualityModel,
        aspectOption: ImageAspectOption,
        sizeOption: ImageSizeOption
    ): Bitmap {
        val sdkAspect = when (aspectOption) {
            ImageAspectOption.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
            ImageAspectOption.PORTRAIT_2_3 -> AspectRatio.PORTRAIT_2x3
            ImageAspectOption.LANDSCAPE_3_2 -> AspectRatio.LANDSCAPE_3x2
            ImageAspectOption.PORTRAIT_3_4 -> AspectRatio.PORTRAIT_3x4
            ImageAspectOption.LANDSCAPE_4_3 -> AspectRatio.LANDSCAPE_4x3
            ImageAspectOption.PORTRAIT_9_16 -> AspectRatio.PORTRAIT_9x16
            ImageAspectOption.LANDSCAPE_16_9 -> AspectRatio.LANDSCAPE_16x9
            ImageAspectOption.ULTRAWIDE_21_9 -> AspectRatio.LANDSCAPE_21x9
        }
        val sdkSize = when (sizeOption) {
            ImageSizeOption.SIZE_1K -> ImageSize.SIZE_1K
            ImageSizeOption.SIZE_2K -> ImageSize.SIZE_2K
            ImageSizeOption.SIZE_4K -> ImageSize.SIZE_4K
        }

        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(sdkAspect)
                .setImageSize(sdkSize)
                .build()
        }

        val imageModel = Firebase.ai.generativeModel(
            modelName = qualityModel.modelId,
            generationConfig = config
        )

        val enrichedPrompt =
            "Vivid, rich everyday visual scene ideal for an English learner to describe in detail: $scenePrompt. Clean composition, crisp natural lighting, no embedded text or watermarks."

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(enrichedPrompt)
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
            bitmap ?: throw IllegalStateException("The image model did not return an image. Please try another prompt.")
        }
    }

    // --- 5. AI LISTENING EXERCISE GENERATOR ---

    suspend fun generateListeningExercise(
        cefrLevel: CefrLevel,
        accent: EnglishAccent,
        topic: String
    ): ListeningExercise {
        val prompt = content {
            text(
                """
                Generate a fresh, realistic English listening exercise.
                CEFR Level: ${cefrLevel.code} (${cefrLevel.label})
                Regional Flavor: ${accent.label}
                Topic: $topic
                Keep the script authentic, conversational, 50–80 words, with 1 comprehension question and 4 clear options.
                """.trimIndent()
            )
        }
        val rawJson = streamJsonWithFallback(primaryListeningModel, fallbackListeningModel, prompt)
        return parseListeningExercise(rawJson, cefrLevel, accent)
    }

    // --- 6. CEFR PLACEMENT ASSESSMENT ---

    suspend fun evaluateCefrAssessment(
        qaPairs: List<Pair<String, String>>
    ): AssessmentResult {
        val transcript = qaPairs.mapIndexed { idx, (q, a) ->
            "Q${idx + 1}: $q\nLearner Answer: $a"
        }.joinToString("\n\n")

        val prompt = content {
            text(
                """
                Evaluate this English learner's placement responses according to CEFR (A1 to C2).
                Be realistic and fair—base the CEFR estimate on demonstrated grammar range, natural phrasing, cohesion, and vocabulary precision.

                $transcript
                """.trimIndent()
            )
        }
        val rawJson = streamJsonWithFallback(primaryAssessmentModel, fallbackAssessmentModel, prompt)
        return parseAssessmentResult(rawJson)
    }

    // --- 7. AI VOCABULARY PACK GENERATOR ---

    suspend fun generateVocabularyPack(
        topic: String,
        cefrLevel: CefrLevel
    ): List<SuggestedVocab> {
        val prompt = content {
            text(
                """
                Generate 4 high-impact, natural everyday English words or idiomatic expressions for topic: "$topic" at CEFR level ${cefrLevel.code}.
                Include accurate English meaning, clear Indonesian meaning, natural example sentence, IPA, and 2–3 synonyms.
                """.trimIndent()
            )
        }
        val rawJson = streamJsonWithFallback(primaryVocabModel, fallbackVocabModel, prompt)
        return parseVocabularyPack(rawJson)
    }

    // --- JSON PARSERS ---

    internal fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("AI response was empty.")
        }
        val withoutFences = trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = withoutFences.indexOf('{')
        val end = withoutFences.lastIndexOf('}')
        if (start < 0 || end <= start) {
            throw IllegalStateException("AI response was not valid JSON.")
        }
        val jsonSlice = withoutFences.substring(start, end + 1)
        return try {
            JSONObject(jsonSlice)
        } catch (e: JSONException) {
            throw IllegalStateException("AI response was not valid JSON.", e)
        }
    }

    internal fun parseTutorTurnResult(rawJson: String, originalSentence: String): TutorTurnResult {
        val obj = extractJsonObject(rawJson)
        val difficultArr = obj.optJSONArray("difficultWords")
        val difficultWords = if (difficultArr != null) {
            (0 until difficultArr.length())
                .map { difficultArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val vocabArr = obj.optJSONArray("suggestedVocab")
        val suggestedVocab = if (vocabArr != null) {
            (0 until vocabArr.length())
                .mapNotNull { idx -> vocabArr.optJSONObject(idx)?.let(::parseVocabObject) }
                .filter { it.word.isNotBlank() }
        } else {
            emptyList()
        }
        val tutorReply = obj.optString("tutorReply", "").trim()
            .ifBlank { "Let's keep practicing—could you tell me a bit more about that?" }

        return TutorTurnResult(
            tutorReply = tutorReply,
            grammarFeedback = GrammarFeedback(
                hasIssues = obj.optBoolean("hasGrammarIssues", false),
                originalSentence = originalSentence,
                correctedSentence = obj.optString("correctedSentence", originalSentence).ifBlank { originalSentence },
                naturalExpression = obj.optString("naturalExpression", originalSentence).ifBlank { originalSentence },
                explanation = obj.optString("grammarExplanation", "")
            ),
            pronunciationEstimate = PronunciationEstimate(
                overallScore = obj.optInt("pronunciationScore", 75).coerceIn(0, 100),
                stressAndRhythmTip = obj.optString("stressAndRhythmTip", ""),
                clarityNote = obj.optString("clarityNote", ""),
                difficultWords = difficultWords,
                practicePhrase = obj.optString("practicePhrase", "")
            ),
            fluencyScore = obj.optInt("fluencyScore", 75).coerceIn(0, 100),
            grammarScore = obj.optInt("grammarScore", 75).coerceIn(0, 100),
            suggestedVocab = suggestedVocab,
            coachingHint = obj.optString("coachingHint", "")
        )
    }

    internal fun parseListeningExercise(
        rawJson: String,
        cefrLevel: CefrLevel,
        accent: EnglishAccent
    ): ListeningExercise {
        val obj = extractJsonObject(rawJson)
        val optionsArr = obj.optJSONArray("options")
        val options = if (optionsArr != null) {
            (0 until optionsArr.length())
                .map { optionsArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        if (options.size < 2) {
            throw IllegalStateException("Listening exercise returned incomplete options.")
        }
        val script = obj.optString("script", "").trim()
        if (script.isEmpty()) {
            throw IllegalStateException("Listening exercise returned an empty script.")
        }
        val phrasesArr = obj.optJSONArray("keyPhrases")
        val phrases = if (phrasesArr != null) {
            (0 until phrasesArr.length())
                .map { phrasesArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        return ListeningExercise(
            title = obj.optString("title", "").trim().ifBlank { "Everyday Listening Practice" },
            accent = accent,
            cefrLevel = cefrLevel.code,
            script = script,
            comprehensionQuestion = obj.optString("comprehensionQuestion", "").trim()
                .ifBlank { "What is the main point of this audio clip?" },
            options = options,
            correctOptionIndex = obj.optInt("correctOptionIndex", 0).coerceIn(0, options.lastIndex),
            keyPhrases = phrases
        )
    }

    internal fun parseAssessmentResult(rawJson: String): AssessmentResult {
        val obj = extractJsonObject(rawJson)
        val strengthsArr = obj.optJSONArray("strengths")
        val strengths = if (strengthsArr != null) {
            (0 until strengthsArr.length())
                .map { strengthsArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val focusArr = obj.optJSONArray("focusAreas")
        val focusAreas = if (focusArr != null) {
            (0 until focusArr.length())
                .map { focusArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        return AssessmentResult(
            estimatedCefr = CefrLevel.fromCode(obj.optString("estimatedCefr", "B1")),
            fluencyScore = obj.optInt("fluencyScore", 65).coerceIn(0, 100),
            grammarScore = obj.optInt("grammarScore", 65).coerceIn(0, 100),
            vocabularyScore = obj.optInt("vocabularyScore", 65).coerceIn(0, 100),
            strengths = strengths,
            focusAreas = focusAreas,
            recommendedGoal = obj.optString("recommendedGoal", "Build daily speaking confidence")
                .ifBlank { "Build daily speaking confidence" }
        )
    }

    internal fun parseVocabularyPack(rawJson: String): List<SuggestedVocab> {
        val obj = extractJsonObject(rawJson)
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length())
            .mapNotNull { i -> arr.optJSONObject(i)?.let(::parseVocabObject) }
            .filter { it.word.isNotBlank() }
    }

    private fun parseVocabObject(v: JSONObject): SuggestedVocab {
        val synArr = v.optJSONArray("synonyms")
        val syns = if (synArr != null) {
            (0 until synArr.length())
                .map { synArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        return SuggestedVocab(
            word = v.optString("word", "").trim(),
            meaningEn = v.optString("meaningEn", "").trim(),
            meaningId = v.optString("meaningId", "").trim(),
            exampleSentence = v.optString("exampleSentence", "").trim(),
            ipa = v.optString("ipa", "").trim(),
            synonyms = syns,
            cefrLevel = CefrLevel.fromCode(v.optString("cefrLevel", "B1")).code
        )
    }

    private fun scaleBitmapSafely(source: Bitmap, maxEdge: Int): Bitmap {
        val maxDim = maxOf(source.width, source.height)
        if (maxDim <= maxEdge) return source
        val scale = maxEdge.toFloat() / maxDim.toFloat()
        return source.scale(
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1)
        )
    }
}
