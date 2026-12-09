package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

fun isFirebaseConfigured(context: Context): Boolean =
    FirebaseApp.getApps(context).isNotEmpty()

fun configureAppCheck(context: Context, @Suppress("UNUSED_PARAMETER") intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (!isFirebaseConfigured(context)) {
            Log.w(TAG, "FirebaseApp is not configured (missing google-services.json); skipping initialization.")
            return
        }
        Log.i(TAG, "Firebase initialized without App Check provider.")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase", e)
    }
}
