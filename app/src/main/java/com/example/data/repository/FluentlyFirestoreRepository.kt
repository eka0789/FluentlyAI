package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ConversationTurn
import com.example.data.model.DailyActivity
import com.example.data.model.PracticeSession
import com.example.data.model.UserProfile
import com.example.data.model.VocabularyItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FluentlyFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUid(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Session user changed; refusing cross-user access." }
        }
        return uid
    }

    fun todayDateKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireSignedInUid(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "English Learner" }.take(80)
                val safeEmail = email.trim().take(120)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail.isNotEmpty()) put("email", safeEmail)
                    put("cefrLevel", "B1")
                    put("targetGoal", "Speak Naturally & Confidently")
                    put("preferredAccent", "US")
                    put("correctionMode", "GENTLE")
                    put("speakingSpeed", 1.0)
                    put("indonesianHelpEnabled", true)
                    put("darkThemeEnabled", true)
                    put("onboardingCompleted", false)
                    put("dailyGoalMinutes", 15L)
                    put("totalSpeakingMinutes", 0L)
                    put("totalSessions", 0L)
                    put("streakDays", 1L)
                    put("confidenceScore", 60L)
                    put("fluencyScore", 65L)
                    put("grammarScore", 65L)
                    put("pronunciationScore", 65L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSessionCompletionMetrics(
        userId: String,
        currentProfile: UserProfile,
        addedMinutes: Long,
        fluencyScore: Int,
        grammarScore: Int,
        pronunciationScore: Int,
        updatedCefr: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val today = todayDateKey()
            val newSessions = currentProfile.totalSessions + 1L
            val newMinutes = currentProfile.totalSpeakingMinutes + addedMinutes.coerceAtLeast(1L)
            val newStreak = if (currentProfile.lastPracticeDate == today) {
                currentProfile.streakDays.coerceAtLeast(1L)
            } else {
                currentProfile.streakDays + 1L
            }

            // Running weighted average so objective progress reflects real performance
            val blendedFluency = if (currentProfile.totalSessions == 0L) fluencyScore.toLong()
            else ((currentProfile.fluencyScore * 3 + fluencyScore) / 4).coerceIn(0L, 100L)
            val blendedGrammar = if (currentProfile.totalSessions == 0L) grammarScore.toLong()
            else ((currentProfile.grammarScore * 3 + grammarScore) / 4).coerceIn(0L, 100L)
            val blendedPron = if (currentProfile.totalSessions == 0L) pronunciationScore.toLong()
            else ((currentProfile.pronunciationScore * 3 + pronunciationScore) / 4).coerceIn(0L, 100L)

            val profileUpdates = buildMap<String, Any> {
                if (updatedCefr != null && updatedCefr in setOf("A1", "A2", "B1", "B2", "C1", "C2")) {
                    put("cefrLevel", updatedCefr)
                }
                put("totalSpeakingMinutes", newMinutes)
                put("totalSessions", newSessions)
                put("streakDays", newStreak)
                put("fluencyScore", blendedFluency)
                put("grammarScore", blendedGrammar)
                put("pronunciationScore", blendedPron)
                put("lastPracticeDate", today)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(profileUpdates).await()

            // Upsert today's daily activity document
            val dayRef = db.collection("users").document(uid)
                .collection("daily_activity").document(today)
            val daySnap = dayRef.get().await()
            if (daySnap.exists()) {
                val existingMins = (daySnap.getLong("speakingMinutes") ?: 0L)
                val existingSess = (daySnap.getLong("sessionsCompleted") ?: 0L)
                dayRef.update(
                    mapOf(
                        "speakingMinutes" to (existingMins + addedMinutes.coerceAtLeast(1L)).coerceAtMost(1440L),
                        "sessionsCompleted" to (existingSess + 1L).coerceAtMost(500L),
                        "fluencyScore" to fluencyScore.toLong().coerceIn(0L, 100L),
                        "grammarScore" to grammarScore.toLong().coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                dayRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to today,
                        "speakingMinutes" to addedMinutes.coerceIn(1L, 1440L),
                        "sessionsCompleted" to 1L,
                        "vocabReviewed" to 0L,
                        "fluencyScore" to fluencyScore.toLong().coerceIn(0L, 100L),
                        "grammarScore" to grammarScore.toLong().coerceIn(0L, 100L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRACTICE SESSIONS & TURNS ---

    fun observeSessions(userId: String): Flow<List<PracticeSession>> = flow {
        val uid = requireSignedInUid(userId)
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PracticeSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSession(
        userId: String,
        title: String,
        mode: String,
        accent: String,
        scenarioId: String? = null
    ): Result<String> {
        val path = "users/$userId/sessions"
        return try {
            val uid = requireSignedInUid(userId)
            val docRef = db.collection("users").document(uid).collection("sessions").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("title", title.trim().ifBlank { "Speaking Practice" }.take(120))
                put("mode", mode)
                if (!scenarioId.isNullOrBlank()) put("scenarioId", scenarioId.take(80))
                put("accent", accent)
                put("durationMinutes", 1L)
                put("turnCount", 0L)
                put("fluencyScore", 70L)
                put("grammarScore", 70L)
                put("pronunciationScore", 70L)
                put("summaryFeedback", "")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSessionSummary(
        userId: String,
        sessionId: String,
        durationMinutes: Long,
        turnCount: Long,
        fluencyScore: Int,
        grammarScore: Int,
        pronunciationScore: Int,
        summaryFeedback: String
    ): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireSignedInUid(userId)
            require(sessionId.isNotBlank())
            db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .update(
                    mapOf(
                        "durationMinutes" to durationMinutes.coerceIn(0L, 300L),
                        "turnCount" to turnCount.coerceIn(0L, 500L),
                        "fluencyScore" to fluencyScore.toLong().coerceIn(0L, 100L),
                        "grammarScore" to grammarScore.toLong().coerceIn(0L, 100L),
                        "pronunciationScore" to pronunciationScore.toLong().coerceIn(0L, 100L),
                        "summaryFeedback" to summaryFeedback.take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveConversationTurn(
        userId: String,
        sessionId: String,
        turn: ConversationTurn
    ): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId/messages"
        return try {
            val uid = requireSignedInUid(userId)
            val docRef = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
                .collection("messages").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("role", if (turn.role == "TUTOR") "TUTOR" else "USER")
                put("text", turn.text.trim().ifBlank { "..." }.take(4000))
                if (turn.correctedText.isNotBlank()) put("correctedText", turn.correctedText.take(4000))
                if (turn.naturalText.isNotBlank()) put("naturalText", turn.naturalText.take(4000))
                if (turn.grammarExplanation.isNotBlank()) put("grammarExplanation", turn.grammarExplanation.take(2000))
                if (turn.pronunciationTip.isNotBlank()) put("pronunciationTip", turn.pronunciationTip.take(1000))
                put("estimatedPronunciationScore", turn.estimatedPronunciationScore.coerceIn(0L, 100L))
                put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- VOCABULARY LIBRARY (SPACED REPETITION) ---

    fun observeVocabulary(userId: String): Flow<List<VocabularyItem>> = flow {
        val uid = requireSignedInUid(userId)
        val path = "users/$uid/vocabulary"
        emitAll(
            db.collection("users").document(uid).collection("vocabulary")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        VocabularyItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveVocabularyItem(userId: String, item: VocabularyItem): Result<Unit> {
        val path = "users/$userId/vocabulary"
        return try {
            val uid = requireSignedInUid(userId)
            val docRef = db.collection("users").document(uid).collection("vocabulary").document()
            val safeSynonyms = item.synonyms.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10)
            val safeCefr = if (item.cefrLevel in setOf("A1", "A2", "B1", "B2", "C1", "C2")) item.cefrLevel else "B1"
            val payload = mapOf(
                "userId" to uid,
                "word" to item.word.trim().ifBlank { "phrase" }.take(100),
                "meaningEn" to item.meaningEn.trim().ifBlank { "Useful English expression" }.take(400),
                "meaningId" to item.meaningId.trim().ifBlank { "Ungkapan bahasa Inggris alami" }.take(400),
                "exampleSentence" to item.exampleSentence.trim().ifBlank { "I used this phrase today." }.take(500),
                "ipa" to item.ipa.trim().take(120),
                "synonyms" to safeSynonyms,
                "cefrLevel" to safeCefr,
                "status" to "NEW",
                "reviewCount" to 0L,
                "nextReviewEpochMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewVocabularyItem(
        userId: String,
        vocabId: String,
        rememberedWell: Boolean,
        currentReviewCount: Long
    ): Result<Unit> {
        val path = "users/$userId/vocabulary/$vocabId"
        return try {
            val uid = requireSignedInUid(userId)
            require(vocabId.isNotBlank())
            val nextCount = (currentReviewCount + 1L).coerceAtMost(10000L)
            val nextStatus = when {
                rememberedWell && nextCount >= 3L -> "MASTERED"
                rememberedWell -> "LEARNING"
                else -> "NEW"
            }
            val intervalDays = when {
                !rememberedWell -> 1L
                nextCount == 1L -> 2L
                nextCount == 2L -> 5L
                else -> 14L
            }
            val nextReviewMs = System.currentTimeMillis() + intervalDays * 86_400_000L
            db.collection("users").document(uid)
                .collection("vocabulary").document(vocabId)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "reviewCount" to nextCount,
                        "nextReviewEpochMs" to nextReviewMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // Increment today's vocabReviewed metric
            val today = todayDateKey()
            val dayRef = db.collection("users").document(uid)
                .collection("daily_activity").document(today)
            val daySnap = dayRef.get().await()
            if (daySnap.exists()) {
                val prev = daySnap.getLong("vocabReviewed") ?: 0L
                dayRef.update(
                    mapOf(
                        "vocabReviewed" to (prev + 1L).coerceAtMost(1000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                dayRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to today,
                        "speakingMinutes" to 0L,
                        "sessionsCompleted" to 0L,
                        "vocabReviewed" to 1L,
                        "fluencyScore" to 70L,
                        "grammarScore" to 70L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVocabularyItem(userId: String, vocabId: String): Result<Unit> {
        val path = "users/$userId/vocabulary/$vocabId"
        return try {
            val uid = requireSignedInUid(userId)
            require(vocabId.isNotBlank())
            db.collection("users").document(uid)
                .collection("vocabulary").document(vocabId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DAILY ACTIVITY ---

    fun observeDailyActivity(userId: String): Flow<List<DailyActivity>> = flow {
        val uid = requireSignedInUid(userId)
        val path = "users/$uid/daily_activity"
        emitAll(
            db.collection("users").document(uid).collection("daily_activity")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DailyActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).reversed()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }
}
