package com.example.core

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

internal fun formatSafeFirestoreDiagnostic(
    rootError: Throwable,
    operationType: OperationType,
    path: String?,
    isSignedIn: Boolean,
    providerIds: List<String>
): String {
    val errorCode = (rootError as? FirebaseFirestoreException)?.code?.name
    val errorInfoJson = JSONObject().apply {
        put("errorType", rootError::class.java.simpleName.ifBlank { "Exception" })
        if (errorCode != null) put("errorCode", errorCode)
        put("operationType", operationType.value)
        put("path", path)
        put("isSignedIn", isSignedIn)
        put("providerIds", JSONArray(providerIds))
    }
    return errorInfoJson.toString()
}

internal fun toUserSafeFirestoreMessage(rootError: Throwable): String {
    val fsCode = (rootError as? FirebaseFirestoreException)?.code
    return when (fsCode) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Access denied. Please sign in again."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud service temporarily unavailable. Please check your internet connection."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Request timed out. Please try again."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Service is busy right now. Please try again in a moment."
        else ->
            "Unable to sync cloud data right now. Please try again."
    }
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerIds = currentUser?.providerData?.map { it.providerId } ?: emptyList()

    val diagnosticJson = formatSafeFirestoreDiagnostic(
        rootError = rootError,
        operationType = operationType,
        path = path,
        isSignedIn = currentUser != null,
        providerIds = providerIds
    )
    Log.e("FirestoreError", "Firestore Error: $diagnosticJson")
    return toUserSafeFirestoreMessage(rootError)
}
