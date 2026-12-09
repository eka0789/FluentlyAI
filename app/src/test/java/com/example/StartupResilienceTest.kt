package com.example

import android.annotation.SuppressLint
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.configureAppCheck
import com.example.core.isFirebaseConfigured
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupResilienceTest {

    @SuppressLint("DiscouragedApi")
    @Test
    fun `configureAppCheck runs safely with or without google-services json`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        configureAppCheck(context, null)
        val hasGoogleAppId = context.resources.getIdentifier(
            "google_app_id",
            "string",
            context.packageName
        ) != 0
        if (!hasGoogleAppId) {
            assertFalse(isFirebaseConfigured(context))
        }
    }

    @Test
    fun `MainActivity launches safely regardless of Firebase configuration`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }
}
