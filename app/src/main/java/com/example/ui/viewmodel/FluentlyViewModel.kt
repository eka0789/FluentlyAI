package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ai.FluentlyAiService
import com.example.data.catalog.FluentlyCatalog
import com.example.data.model.AssessmentResult
import com.example.data.model.CefrLevel
import com.example.data.model.ConversationTurn
import com.example.data.model.CorrectionMode
import com.example.data.model.DailyActivity
import com.example.data.model.EnglishAccent
import com.example.data.model.GrammarFeedback
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageQualityModel
import com.example.data.model.ImageSizeOption
import com.example.data.model.ListeningExercise
import com.example.data.model.PracticeMode
import com.example.data.model.PracticeSession
import com.example.data.model.PronunciationDrill
import com.example.data.model.PronunciationEstimate
import com.example.data.model.Scenario
import com.example.data.model.SuggestedVocab
import com.example.data.model.ThinkPrompt
import com.example.data.model.TutorTurnResult
import com.example.data.model.UserProfile
import com.example.data.model.VocabularyItem
import com.example.data.repository.FluentlyFirestoreRepository
import com.example.data.speech.SpeechCoachController
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "FluentlyViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

data class ChatBubbleItem(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val grammarFeedback: GrammarFeedback? = null,
    val pronunciationEstimate: PronunciationEstimate? = null,
    val suggestedVocab: List<SuggestedVocab> = emptyList(),
    val coachingHint: String = ""
)

data class VoiceSessionUiState(
    val activeSessionId: String? = null,
    val activeScenario: Scenario? = null,
    val messages: List<ChatBubbleItem> = emptyList(),
    val isGeneratingReply: Boolean = false,
    val handsFreeMode: Boolean = false,
    val showHint: Boolean = false,
    val latestHint: String = "",
    val errorMessage: String? = null,
    val sessionStartedAtMs: Long = System.currentTimeMillis(),
    val fluencyScores: List<Int> = emptyList(),
    val grammarScores: List<Int> = emptyList(),
    val pronunciationScores: List<Int> = emptyList(),
    val isSavingSession: Boolean = false,
    val savedAtUserTurnCount: Int = 0,
    val sessionSavedNotice: String? = null
)

data class ThinkStudioUiState(
    val selectedPrompt: ThinkPrompt = FluentlyCatalog.thinkPrompts.first(),
    val customScenePrompt: String = FluentlyCatalog.thinkPrompts.first().defaultScenePrompt,
    val selectedModel: ImageQualityModel = ImageQualityModel.FAST,
    val selectedAspect: ImageAspectOption = ImageAspectOption.LANDSCAPE_16_9,
    val selectedSize: ImageSizeOption = ImageSizeOption.SIZE_1K,
    val imageState: ImageGenUiState = ImageGenUiState.Idle,
    val userResponseText: String = "",
    val isEvaluating: Boolean = false,
    val evaluationResult: TutorTurnResult? = null,
    val evaluationError: String? = null
)

data class PronunciationUiState(
    val selectedDrill: PronunciationDrill = FluentlyCatalog.pronunciationDrills.first(),
    val capturedTranscript: String = "",
    val isEvaluating: Boolean = false,
    val result: TutorTurnResult? = null,
    val errorMessage: String? = null
)

data class ListeningUiState(
    val selectedTopic: String = "Coffee Shop Catch-Up",
    val isGenerating: Boolean = false,
    val exercise: ListeningExercise? = null,
    val showTranscript: Boolean = false,
    val selectedOptionIndex: Int? = null,
    val dictationText: String = "",
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
)

data class AssessmentUiState(
    val answers: List<String> = List(FluentlyCatalog.assessmentQuestions.size) { "" },
    val isEvaluating: Boolean = false,
    val result: AssessmentResult? = null,
    val errorMessage: String? = null
)

class FluentlyViewModel(
    private val repository: FluentlyFirestoreRepository,
    private val aiService: FluentlyAiService,
    val speechController: SpeechCoachController,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return fsErr ?: error
    }

    val profileState: StateFlow<DataUiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, DataUiState<UserProfile>> { profile ->
            if (profile != null) DataUiState.Success(profile) else DataUiState.Loading
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Profile stream error", root)
            emit(DataUiState.Error("Failed to load profile. Check your connection and try again."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val sessionsState: StateFlow<DataUiState<List<PracticeSession>>> = repository.observeSessions(currentUserId)
        .map<List<PracticeSession>, DataUiState<List<PracticeSession>>> { DataUiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Sessions stream error", root)
            emit(DataUiState.Error("Failed to load practice sessions."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val vocabularyState: StateFlow<DataUiState<List<VocabularyItem>>> = repository.observeVocabulary(currentUserId)
        .map<List<VocabularyItem>, DataUiState<List<VocabularyItem>>> { DataUiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Vocabulary stream error", root)
            emit(DataUiState.Error("Failed to load vocabulary library."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val dailyActivityState: StateFlow<DataUiState<List<DailyActivity>>> = repository.observeDailyActivity(currentUserId)
        .map<List<DailyActivity>, DataUiState<List<DailyActivity>>> { DataUiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Daily activity stream error", root)
            emit(DataUiState.Error("Failed to load daily analytics."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    private val _voiceState = MutableStateFlow(VoiceSessionUiState())
    val voiceState: StateFlow<VoiceSessionUiState> = _voiceState.asStateFlow()

    private val _thinkState = MutableStateFlow(ThinkStudioUiState())
    val thinkState: StateFlow<ThinkStudioUiState> = _thinkState.asStateFlow()

    private val _pronunciationState = MutableStateFlow(PronunciationUiState())
    val pronunciationState: StateFlow<PronunciationUiState> = _pronunciationState.asStateFlow()

    private val _listeningState = MutableStateFlow(ListeningUiState())
    val listeningState: StateFlow<ListeningUiState> = _listeningState.asStateFlow()

    private val _assessmentState = MutableStateFlow(AssessmentUiState())
    val assessmentState: StateFlow<AssessmentUiState> = _assessmentState.asStateFlow()

    private val _actionToast = MutableStateFlow<String?>(null)
    val actionToast: StateFlow<String?> = _actionToast.asStateFlow()

    private val _isGeneratingVocabPack = MutableStateFlow(false)
    val isGeneratingVocabPack: StateFlow<Boolean> = _isGeneratingVocabPack.asStateFlow()

    private var activeVoiceTurnJob: Job? = null
    private var imageGenJob: Job? = null
    private var thinkEvalJob: Job? = null
    private var pronunciationJob: Job? = null
    private var listeningJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
        }
        startNewVoiceSession(scenario = null)
    }

    fun todayDateKey(): String = repository.todayDateKey()

    fun clearToast() {
        _actionToast.value = null
    }

    fun currentProfileOrDefault(): UserProfile =
        (profileState.value as? DataUiState.Success)?.data ?: UserProfile(userId = currentUserId)

    // --- ONBOARDING & PREFERENCES ---

    fun completeOnboarding(
        cefrLevel: CefrLevel,
        targetGoal: String,
        accent: EnglishAccent,
        dailyGoalMinutes: Long
    ) {
        viewModelScope.launch {
            val result = repository.updateProfilePreferences(
                currentUserId,
                mapOf(
                    "cefrLevel" to cefrLevel.code,
                    "targetGoal" to targetGoal.trim().ifBlank { "Speak Naturally" }.take(80),
                    "preferredAccent" to accent.code,
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5L, 120L),
                    "onboardingCompleted" to true
                )
            )
            if (result.isFailure) {
                _actionToast.value = "Could not save onboarding preferences."
            }
        }
    }

    fun updatePreference(updates: Map<String, Any>) {
        viewModelScope.launch {
            val res = repository.updateProfilePreferences(currentUserId, updates)
            if (res.isFailure) {
                _actionToast.value = "Failed to sync setting."
            }
        }
    }

    // --- VOICE CONVERSATION & REAL-LIFE SCENARIOS ---

    fun startNewVoiceSession(scenario: Scenario?) {
        activeVoiceTurnJob?.cancel()
        speechController.stopSpeaking()
        speechController.stopListening()
        val opening = scenario?.openingLine
            ?: "Hey! Good to see you. What's been on your mind today, or is there a topic you'd like to practice talking through in English?"

        _voiceState.value = VoiceSessionUiState(
            activeSessionId = null,
            activeScenario = scenario,
            messages = listOf(
                ChatBubbleItem(
                    id = "welcome_${System.currentTimeMillis()}",
                    isUser = false,
                    text = opening,
                    coachingHint = scenario?.let { "Try using: ${it.keyVocabulary.joinToString(", ")}" }
                        ?: "Speak naturally in full sentences—don't worry about small mistakes!"
                )
            ),
            latestHint = scenario?.let { "Goal: ${it.userGoal}" } ?: "Tap the microphone or type a response to begin.",
            sessionStartedAtMs = System.currentTimeMillis()
        )
    }

    fun toggleHandsFreeMode() {
        _voiceState.update { it.copy(handsFreeMode = !it.handsFreeMode) }
    }

    fun toggleHintVisibility() {
        _voiceState.update { it.copy(showHint = !it.showHint) }
    }

    fun speakText(text: String, speedOverride: Float? = null) {
        val profile = currentProfileOrDefault()
        val accent = EnglishAccent.fromCode(profile.preferredAccent)
        val speed = speedOverride ?: profile.speakingSpeed.toFloat()
        speechController.speak(text, accent, speed)
    }

    fun sendVoiceMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _voiceState.value.isGeneratingReply) return

        val profile = currentProfileOrDefault()
        val accent = EnglishAccent.fromCode(profile.preferredAccent)
        val cefr = CefrLevel.fromCode(profile.cefrLevel)
        val correctionMode = CorrectionMode.fromCode(profile.correctionMode)
        val currentState = _voiceState.value

        val tempUserBubbleId = "user_${System.currentTimeMillis()}"
        _voiceState.update {
            it.copy(
                messages = it.messages + ChatBubbleItem(
                    id = tempUserBubbleId,
                    isUser = true,
                    text = trimmed
                ),
                isGeneratingReply = true,
                errorMessage = null,
                sessionSavedNotice = null
            )
        }

        activeVoiceTurnJob?.cancel()
        activeVoiceTurnJob = viewModelScope.launch {
            try {
                // Lazily create Firestore session document on first user turn
                var sessionId = currentState.activeSessionId
                if (sessionId == null) {
                    val created = repository.createSession(
                        userId = currentUserId,
                        title = currentState.activeScenario?.title ?: "AI Voice Coaching Session",
                        mode = if (currentState.activeScenario != null) PracticeMode.SCENARIO.code else PracticeMode.VOICE_CHAT.code,
                        accent = accent.code,
                        scenarioId = currentState.activeScenario?.id
                    )
                    sessionId = created.getOrNull()
                    if (sessionId != null) {
                        _voiceState.update { it.copy(activeSessionId = sessionId) }
                    }
                }

                val historyPairs = currentState.messages.map { bubble ->
                    (if (bubble.isUser) "Learner" else "Fluently Tutor") to bubble.text
                }

                val result = aiService.sendVoiceTutorTurn(
                    userUtterance = trimmed,
                    recentHistory = historyPairs,
                    cefrLevel = cefr,
                    accent = accent,
                    correctionMode = correctionMode,
                    indonesianHelp = profile.indonesianHelpEnabled,
                    scenario = currentState.activeScenario
                )

                val tutorBubble = ChatBubbleItem(
                    id = "tutor_${System.currentTimeMillis()}",
                    isUser = false,
                    text = result.tutorReply,
                    suggestedVocab = result.suggestedVocab,
                    coachingHint = result.coachingHint
                )

                _voiceState.update { state ->
                    val updatedMessages = state.messages.map { bubble ->
                        if (bubble.id == tempUserBubbleId) {
                            bubble.copy(
                                grammarFeedback = result.grammarFeedback,
                                pronunciationEstimate = result.pronunciationEstimate
                            )
                        } else bubble
                    } + tutorBubble

                    state.copy(
                        messages = updatedMessages,
                        isGeneratingReply = false,
                        latestHint = result.coachingHint.ifBlank { state.latestHint },
                        fluencyScores = state.fluencyScores + result.fluencyScore,
                        grammarScores = state.grammarScores + result.grammarScore,
                        pronunciationScores = state.pronunciationScores + result.pronunciationEstimate.overallScore
                    )
                }

                // Speak AI tutor response naturally using user's accent & speed
                speakText(result.tutorReply)

                // Persist both turns to Firestore
                if (sessionId != null) {
                    repository.saveConversationTurn(
                        currentUserId,
                        sessionId,
                        ConversationTurn(
                            userId = currentUserId,
                            role = "USER",
                            text = trimmed,
                            correctedText = result.grammarFeedback.correctedSentence,
                            naturalText = result.grammarFeedback.naturalExpression,
                            grammarExplanation = result.grammarFeedback.explanation,
                            pronunciationTip = result.pronunciationEstimate.stressAndRhythmTip,
                            estimatedPronunciationScore = result.pronunciationEstimate.overallScore.toLong()
                        )
                    )
                    repository.saveConversationTurn(
                        currentUserId,
                        sessionId,
                        ConversationTurn(
                            userId = currentUserId,
                            role = "TUTOR",
                            text = result.tutorReply,
                            estimatedPronunciationScore = 100L
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tutor timed out", e)
                _voiceState.update {
                    it.copy(
                        isGeneratingReply = false,
                        errorMessage = "The AI coach took too long to respond. Please try sending your turn again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tutor turn failed", e)
                _voiceState.update {
                    it.copy(
                        isGeneratingReply = false,
                        errorMessage = e.localizedMessage ?: "AI tutor request failed. Please check your connection."
                    )
                }
            }
        }
    }

    fun completeAndSaveVoiceSession() {
        val state = _voiceState.value
        if (state.isSavingSession) return
        val userTurns = state.messages.count { it.isUser }
        if (userTurns == 0) {
            _actionToast.value = "Speak or send at least one turn before saving the session."
            return
        }
        if (userTurns <= state.savedAtUserTurnCount) {
            _actionToast.value = "Session already saved. Keep speaking or start a new chat!"
            return
        }
        val elapsedMins = ((System.currentTimeMillis() - state.sessionStartedAtMs) / 60_000L).coerceAtLeast(1L)
        val avgFluency = if (state.fluencyScores.isNotEmpty()) state.fluencyScores.average().toInt() else 75
        val avgGrammar = if (state.grammarScores.isNotEmpty()) state.grammarScores.average().toInt() else 75
        val avgPron = if (state.pronunciationScores.isNotEmpty()) state.pronunciationScores.average().toInt() else 75
        val profile = currentProfileOrDefault()

        _voiceState.update { it.copy(isSavingSession = true) }
        viewModelScope.launch {
            try {
                state.activeSessionId?.let { sid ->
                    repository.updateSessionSummary(
                        userId = currentUserId,
                        sessionId = sid,
                        durationMinutes = elapsedMins,
                        turnCount = state.messages.size.toLong(),
                        fluencyScore = avgFluency,
                        grammarScore = avgGrammar,
                        pronunciationScore = avgPron,
                        summaryFeedback = "Completed $userTurns speaking turns. Fluency $avgFluency%, Grammar $avgGrammar%, Est. Pronunciation $avgPron%."
                    )
                }
                val metricRes = repository.recordSessionCompletionMetrics(
                    userId = currentUserId,
                    currentProfile = profile,
                    addedMinutes = elapsedMins,
                    fluencyScore = avgFluency,
                    grammarScore = avgGrammar,
                    pronunciationScore = avgPron
                )
                if (metricRes.isSuccess) {
                    _voiceState.update {
                        it.copy(
                            isSavingSession = false,
                            savedAtUserTurnCount = userTurns,
                            sessionSavedNotice = "Session saved! +$elapsedMins min logged to your streak."
                        )
                    }
                    _actionToast.value = "Session saved to your cloud progress!"
                } else {
                    _voiceState.update { it.copy(isSavingSession = false) }
                    _actionToast.value = "Could not update session analytics."
                }
            } catch (e: CancellationException) {
                _voiceState.update { it.copy(isSavingSession = false) }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save voice session", e)
                _voiceState.update { it.copy(isSavingSession = false) }
                _actionToast.value = "Could not update session analytics."
            }
        }
    }

    // --- THINK IN ENGLISH & RUNTIME AI SCENE IMAGE STUDIO ---

    fun selectThinkPrompt(prompt: ThinkPrompt) {
        thinkEvalJob?.cancel()
        _thinkState.update {
            it.copy(
                selectedPrompt = prompt,
                customScenePrompt = prompt.defaultScenePrompt,
                isEvaluating = false,
                evaluationResult = null,
                evaluationError = null
            )
        }
    }

    fun updateThinkScenePrompt(text: String) {
        _thinkState.update { it.copy(customScenePrompt = text) }
    }

    fun selectImageModel(model: ImageQualityModel) {
        _thinkState.update { it.copy(selectedModel = model) }
    }

    fun selectImageAspect(aspect: ImageAspectOption) {
        _thinkState.update { it.copy(selectedAspect = aspect) }
    }

    fun selectImageSize(size: ImageSizeOption) {
        _thinkState.update { it.copy(selectedSize = size) }
    }

    fun updateThinkUserResponse(text: String) {
        _thinkState.update { it.copy(userResponseText = text) }
    }

    fun appendThinkUserResponse(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        _thinkState.update { state ->
            val combined = if (state.userResponseText.isBlank()) cleaned else "${state.userResponseText.trimEnd()} $cleaned"
            state.copy(userResponseText = combined)
        }
    }

    fun generateThinkSceneImage() {
        val state = _thinkState.value
        if (state.imageState is ImageGenUiState.Loading) return
        val prompt = state.customScenePrompt.trim()
        if (prompt.isEmpty()) {
            _thinkState.update {
                it.copy(imageState = ImageGenUiState.Error("Please enter a visual scene prompt first."))
            }
            return
        }

        imageGenJob?.cancel()
        imageGenJob = viewModelScope.launch {
            _thinkState.update { it.copy(imageState = ImageGenUiState.Loading) }
            try {
                val bitmap = aiService.generateSceneImage(
                    scenePrompt = prompt,
                    qualityModel = state.selectedModel,
                    aspectOption = state.selectedAspect,
                    sizeOption = state.selectedSize
                )
                _thinkState.update {
                    it.copy(imageState = ImageGenUiState.Success(bitmap, prompt))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Scene image generation timed out", e)
                _thinkState.update {
                    it.copy(imageState = ImageGenUiState.Error("Image generation timed out after 60 seconds. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene image generation failed", e)
                _thinkState.update {
                    it.copy(
                        imageState = ImageGenUiState.Error(
                            e.localizedMessage ?: "Failed to generate scene image."
                        )
                    )
                }
            }
        }
    }

    fun submitThinkInEnglishResponse() {
        val state = _thinkState.value
        val text = state.userResponseText.trim()
        if (text.isEmpty() || state.isEvaluating) return

        val profile = currentProfileOrDefault()
        val bitmap = (state.imageState as? ImageGenUiState.Success)?.bitmap

        thinkEvalJob?.cancel()
        thinkEvalJob = viewModelScope.launch {
            _thinkState.update { it.copy(isEvaluating = true, evaluationError = null) }
            try {
                val result = aiService.evaluateThinkInEnglish(
                    userDescription = text,
                    promptTitle = state.selectedPrompt.title,
                    instruction = state.selectedPrompt.instruction,
                    sceneBitmap = bitmap,
                    cefrLevel = CefrLevel.fromCode(profile.cefrLevel),
                    indonesianHelp = profile.indonesianHelpEnabled
                )
                _thinkState.update {
                    it.copy(isEvaluating = false, evaluationResult = result)
                }
                speakText(result.tutorReply)

                // Record Think-in-English session metrics
                val sid = repository.createSession(
                    userId = currentUserId,
                    title = "Think in English: ${state.selectedPrompt.title}",
                    mode = PracticeMode.THINK_IN_ENGLISH.code,
                    accent = profile.preferredAccent
                ).getOrNull()
                if (sid != null) {
                    repository.updateSessionSummary(
                        userId = currentUserId,
                        sessionId = sid,
                        durationMinutes = 2L,
                        turnCount = 1L,
                        fluencyScore = result.fluencyScore,
                        grammarScore = result.grammarScore,
                        pronunciationScore = result.pronunciationEstimate.overallScore,
                        summaryFeedback = result.grammarFeedback.naturalExpression.take(500)
                    )
                }
                repository.recordSessionCompletionMetrics(
                    userId = currentUserId,
                    currentProfile = profile,
                    addedMinutes = 2L,
                    fluencyScore = result.fluencyScore,
                    grammarScore = result.grammarScore,
                    pronunciationScore = result.pronunciationEstimate.overallScore
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Think in English evaluation failed", e)
                _thinkState.update {
                    it.copy(
                        isEvaluating = false,
                        evaluationError = e.localizedMessage ?: "Evaluation failed. Please retry."
                    )
                }
            }
        }
    }

    // --- PRONUNCIATION COACH ---

    fun selectPronunciationDrill(drill: PronunciationDrill) {
        pronunciationJob?.cancel()
        _pronunciationState.value = PronunciationUiState(selectedDrill = drill)
    }

    fun evaluatePronunciationAttempt(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty() || _pronunciationState.value.isEvaluating) return
        val drill = _pronunciationState.value.selectedDrill
        val profile = currentProfileOrDefault()

        pronunciationJob?.cancel()
        pronunciationJob = viewModelScope.launch {
            _pronunciationState.update {
                it.copy(capturedTranscript = cleaned, isEvaluating = true, errorMessage = null)
            }
            try {
                val res = aiService.evaluatePronunciationDrill(
                    targetSentence = drill.practiceSentence,
                    spokenTranscript = cleaned,
                    targetSound = drill.targetSound,
                    accent = EnglishAccent.fromCode(profile.preferredAccent),
                    indonesianHelp = profile.indonesianHelpEnabled
                )
                _pronunciationState.update { it.copy(isEvaluating = false, result = res) }
                repository.recordSessionCompletionMetrics(
                    userId = currentUserId,
                    currentProfile = profile,
                    addedMinutes = 1L,
                    fluencyScore = res.fluencyScore,
                    grammarScore = res.grammarScore,
                    pronunciationScore = res.pronunciationEstimate.overallScore
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pronunciation coaching failed", e)
                _pronunciationState.update {
                    it.copy(isEvaluating = false, errorMessage = e.localizedMessage ?: "Pronunciation check failed.")
                }
            }
        }
    }

    // --- LISTENING TRAINER ---

    fun updateListeningSpeed(speed: Float) {
        _listeningState.update { it.copy(playbackSpeed = speed) }
    }

    fun toggleListeningTranscript() {
        _listeningState.update { it.copy(showTranscript = !it.showTranscript) }
    }

    fun selectListeningOption(index: Int) {
        _listeningState.update { it.copy(selectedOptionIndex = index) }
    }

    fun updateListeningDictation(text: String) {
        _listeningState.update { it.copy(dictationText = text) }
    }

    fun generateListeningExercise(topic: String) {
        val profile = currentProfileOrDefault()
        val cefr = CefrLevel.fromCode(profile.cefrLevel)
        val accent = EnglishAccent.fromCode(profile.preferredAccent)

        listeningJob?.cancel()
        listeningJob = viewModelScope.launch {
            _listeningState.update {
                it.copy(
                    selectedTopic = topic,
                    isGenerating = true,
                    errorMessage = null,
                    selectedOptionIndex = null,
                    showTranscript = false,
                    dictationText = ""
                )
            }
            try {
                val exercise = aiService.generateListeningExercise(cefr, accent, topic)
                _listeningState.update { it.copy(isGenerating = false, exercise = exercise) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listening exercise generation failed", e)
                _listeningState.update {
                    it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Could not generate listening clip.")
                }
            }
        }
    }

    // --- VOCABULARY BUILDER (CLOUD-SYNCED SPACED REPETITION) ---

    fun saveSuggestedVocabulary(vocab: SuggestedVocab) {
        viewModelScope.launch {
            val res = repository.saveVocabularyItem(
                currentUserId,
                VocabularyItem(
                    userId = currentUserId,
                    word = vocab.word,
                    meaningEn = vocab.meaningEn,
                    meaningId = vocab.meaningId,
                    exampleSentence = vocab.exampleSentence,
                    ipa = vocab.ipa,
                    synonyms = vocab.synonyms,
                    cefrLevel = vocab.cefrLevel
                )
            )
            _actionToast.value = if (res.isSuccess) {
                "Saved \"${vocab.word}\" to Vocabulary Library!"
            } else {
                "Could not save vocabulary word."
            }
        }
    }

    fun generateAndSaveVocabPack(topic: String) {
        if (_isGeneratingVocabPack.value) return
        val cefr = CefrLevel.fromCode(currentProfileOrDefault().cefrLevel)
        viewModelScope.launch {
            _isGeneratingVocabPack.value = true
            try {
                val pack = aiService.generateVocabularyPack(topic, cefr)
                var savedCount = 0
                pack.forEach { item ->
                    val res = repository.saveVocabularyItem(
                        currentUserId,
                        VocabularyItem(
                            userId = currentUserId,
                            word = item.word,
                            meaningEn = item.meaningEn,
                            meaningId = item.meaningId,
                            exampleSentence = item.exampleSentence,
                            ipa = item.ipa,
                            synonyms = item.synonyms,
                            cefrLevel = item.cefrLevel
                        )
                    )
                    if (res.isSuccess) savedCount++
                }
                _actionToast.value = "Added $savedCount AI vocabulary cards for \"$topic\"!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vocab pack generation failed", e)
                _actionToast.value = e.localizedMessage ?: "Failed to generate vocabulary pack."
            } finally {
                _isGeneratingVocabPack.value = false
            }
        }
    }

    fun reviewVocabularyCard(item: VocabularyItem, rememberedWell: Boolean) {
        viewModelScope.launch {
            val res = repository.reviewVocabularyItem(
                userId = currentUserId,
                vocabId = item.id,
                rememberedWell = rememberedWell,
                currentReviewCount = item.reviewCount
            )
            if (res.isFailure) {
                _actionToast.value = "Failed to update card review status."
            }
        }
    }

    fun deleteVocabularyCard(vocabId: String) {
        viewModelScope.launch {
            repository.deleteVocabularyItem(currentUserId, vocabId)
        }
    }

    // --- CEFR LEVEL ASSESSMENT ---

    fun updateAssessmentAnswer(index: Int, value: String) {
        _assessmentState.update { state ->
            val mutable = state.answers.toMutableList()
            if (index in mutable.indices) mutable[index] = value
            state.copy(answers = mutable)
        }
    }

    fun submitCefrAssessment() {
        val state = _assessmentState.value
        if (state.isEvaluating) return
        if (state.answers.any { it.trim().length < 10 }) {
            _assessmentState.update {
                it.copy(errorMessage = "Please answer all 3 prompts with at least a short sentence each for an accurate CEFR estimate.")
            }
            return
        }
        val pairs = FluentlyCatalog.assessmentQuestions.zip(state.answers)
        val profile = currentProfileOrDefault()

        viewModelScope.launch {
            _assessmentState.update { it.copy(isEvaluating = true, errorMessage = null) }
            try {
                val res = aiService.evaluateCefrAssessment(pairs)
                _assessmentState.update { it.copy(isEvaluating = false, result = res) }
                repository.recordSessionCompletionMetrics(
                    userId = currentUserId,
                    currentProfile = profile,
                    addedMinutes = 3L,
                    fluencyScore = res.fluencyScore,
                    grammarScore = res.grammarScore,
                    pronunciationScore = ((res.fluencyScore + res.vocabularyScore) / 2),
                    updatedCefr = res.estimatedCefr.code
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "CEFR assessment failed", e)
                _assessmentState.update {
                    it.copy(isEvaluating = false, errorMessage = e.localizedMessage ?: "Assessment failed.")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechController.release()
    }

    companion object {
        fun provideFactory(
            currentUserId: String,
            displayName: String,
            email: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = FluentlyFirestoreRepository(db)
                val aiService = FluentlyAiService()
                val speechController = SpeechCoachController(app.applicationContext)
                FluentlyViewModel(
                    repository = repository,
                    aiService = aiService,
                    speechController = speechController,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    }
}
