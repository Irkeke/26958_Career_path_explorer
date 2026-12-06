package com.careerpathexplorer.integration

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume

/**
 * Connects to the Firebase Emulator Suite running on the computer that hosts the Android emulator
 * (10.0.2.2 is that computer, as seen from inside the emulator).
 *
 * Uses a separate FirebaseApp with a "demo-" project id, so the tests can never reach a real
 * Firebase project. Tests are skipped unless the instrumentation argument firebaseEmulators=true
 * is passed (CI passes it after starting the emulators).
 */
object FirebaseEmulators {
    private const val HOST = "10.0.2.2"
    private const val AUTH_PORT = 9099
    private const val FIRESTORE_PORT = 8080
    private const val APP_NAME = "integration-tests"

    @Volatile private var configured = false

    fun assumeAvailable() {
        val enabled = InstrumentationRegistry.getArguments().getString("firebaseEmulators") == "true"
        Assume.assumeTrue("Firebase emulators not requested (pass firebaseEmulators=true)", enabled)
    }

    fun app(context: Context): FirebaseApp {
        FirebaseApp.getApps(context).firstOrNull { it.name == APP_NAME }?.let { return it }
        val options = FirebaseOptions.Builder()
            .setProjectId("demo-career-path")
            .setApplicationId("1:1234567890:android:0000000000000000")
            .setApiKey("AIzaSyDemoKeyForEmulatorOnly00000000000")
            .build()
        return FirebaseApp.initializeApp(context, options, APP_NAME)
    }

    @Synchronized
    fun auth(context: Context): FirebaseAuth {
        configure(context)
        return FirebaseAuth.getInstance(app(context))
    }

    @Synchronized
    fun firestore(context: Context): FirebaseFirestore {
        configure(context)
        return FirebaseFirestore.getInstance(app(context))
    }

    private fun configure(context: Context) {
        if (configured) return
        val app = app(context)
        FirebaseAuth.getInstance(app).useEmulator(HOST, AUTH_PORT)
        FirebaseFirestore.getInstance(app).apply {
            useEmulator(HOST, FIRESTORE_PORT)
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build()
        }
        configured = true
    }
}
