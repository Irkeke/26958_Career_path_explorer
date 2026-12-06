package com.careerpathexplorer.appcheck

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * RELEASE BUILDS ONLY (this file lives in src/release).
 * Uses Play Integrity, which proves requests come from the genuine app installed from Google Play.
 * Register the release signing key's SHA-256 under App Check > Apps > Play Integrity.
 */
object AppCheckSetup {

    const val PROVIDER_NAME = "Play Integrity (release build)"

    fun install(context: Context) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
    }

    fun debugTokenInUse(context: Context): String? = null

    fun tokenWasBuiltIn(): Boolean = false
}
