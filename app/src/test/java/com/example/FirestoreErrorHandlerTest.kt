package com.example

import com.example.core.OperationType
import com.example.core.formatSafeFirestoreDiagnostic
import com.example.core.handleFirestoreError
import com.example.core.toUserSafeFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirestoreErrorHandlerTest {

    @Test
    fun `formatSafeFirestoreDiagnostic never includes email or stack traces`() {
        val err = FirebaseFirestoreException(
            "PERMISSION_DENIED: missing permissions",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        val diagnostic = formatSafeFirestoreDiagnostic(
            rootError = err,
            operationType = OperationType.UPDATE,
            path = "users/uid_123",
            isSignedIn = true,
            providerIds = listOf("google.com")
        )
        assertFalse(diagnostic.contains("email"))
        assertFalse(diagnostic.contains("@"))
        assertTrue(diagnostic.contains("PERMISSION_DENIED"))
        assertTrue(diagnostic.contains("google.com"))
    }

    @Test
    fun `toUserSafeFirestoreMessage maps firestore codes to safe user messages`() {
        val denied = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        assertEquals("Access denied. Please sign in again.", toUserSafeFirestoreMessage(denied))

        val offline = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertEquals(
            "Cloud service temporarily unavailable. Please check your internet connection.",
            toUserSafeFirestoreMessage(offline)
        )
    }

    @Test
    fun `handleFirestoreError is safe when Firebase is not initialized and leaks no raw exception details`() {
        val sensitiveInternalError = IllegalStateException("Secret internal path /data/user/0/secret user@example.com")
        val returned = handleFirestoreError(sensitiveInternalError, OperationType.GET, "users/u1")
        assertEquals("Unable to sync cloud data right now. Please try again.", returned)
        assertFalse(returned.contains("user@example.com"))
        assertFalse(returned.contains("/data/user"))
    }
}
