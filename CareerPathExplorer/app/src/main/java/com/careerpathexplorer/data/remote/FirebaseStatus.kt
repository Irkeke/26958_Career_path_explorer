package com.careerpathexplorer.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reports whether Firebase was initialised from app/google-services.json.
 *
 * Firebase auto-initialises through a ContentProvider only when the Google Services
 * plugin ran at build time. Checking here lets the app explain a missing setup
 * instead of crashing on the first FirebaseAuth call.
 */
@Singleton
class FirebaseStatus @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val isConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    val projectId: String?
        get() = FirebaseApp.getApps(context).firstOrNull()?.options?.projectId
}
