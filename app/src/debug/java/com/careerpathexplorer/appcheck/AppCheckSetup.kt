package com.careerpathexplorer.appcheck

import android.content.Context
import android.content.SharedPreferences
import com.careerpathexplorer.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * DEBUG BUILDS ONLY (this file lives in src/debug).
 *
 * Firebase enforces App Check for Firebase AI Logic, so every AI request must carry a
 * token proving it comes from this app. Debug builds use the App Check debug provider.
 *
 * Normally the debug provider makes up a random secret on each fresh install, which
 * would have to be registered again after every reinstall (and every Appetize session).
 * Instead, if APP_CHECK_DEBUG_TOKEN was supplied at build time (a GitHub secret, see
 * README), it is stored where the debug provider looks first, so every debug build uses
 * the one token registered in the Firebase console.
 *
 * The storage names below match StorageHelper in the firebase-appcheck-debug library.
 * Anyone holding a debug APK can use this token, so it is for development and demos only;
 * revoke it in the console at any time. Release builds use Play Integrity (src/release).
 */
object AppCheckSetup {

    const val PROVIDER_NAME = "Debug provider (debug build)"

    private const val PREFS_TEMPLATE = "com.google.firebase.appcheck.debug.store.%s"
    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    fun install(context: Context) {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: return
        val token = BuildConfig.APP_CHECK_DEBUG_TOKEN
        if (token.isNotBlank()) {
            prefs(context, app).edit().putString(DEBUG_SECRET_KEY, token).commit()
        }
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }

    /** The debug token this install sends, so it can be checked against the console. */
    fun debugTokenInUse(context: Context): String? =
        FirebaseApp.getApps(context).firstOrNull()?.let { prefs(context, it).getString(DEBUG_SECRET_KEY, null) }

    fun tokenWasBuiltIn(): Boolean = BuildConfig.APP_CHECK_DEBUG_TOKEN.isNotBlank()

    private fun prefs(context: Context, app: FirebaseApp): SharedPreferences =
        context.getSharedPreferences(PREFS_TEMPLATE.format(app.persistenceKey), Context.MODE_PRIVATE)
}
