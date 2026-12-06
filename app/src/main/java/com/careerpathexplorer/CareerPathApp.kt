package com.careerpathexplorer

import android.app.Application
import com.careerpathexplorer.appcheck.AppCheckSetup
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt is used without its Gradle plugin (the plugin's versions are tied to specific
 * Android Gradle Plugin versions). Without the plugin, Hilt needs this explicit form:
 * the base class goes in the annotation and the app extends the generated Hilt_ class.
 */
@HiltAndroidApp(Application::class)
class CareerPathApp : Hilt_CareerPathApp() {
    override fun onCreate() {
        super.onCreate()
        // Must run before the first Firebase AI request. Does nothing if Firebase isn't configured.
        AppCheckSetup.install(this)
    }
}
