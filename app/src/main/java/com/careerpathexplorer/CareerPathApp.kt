package com.careerpathexplorer

import android.app.Application
import com.careerpathexplorer.appcheck.AppCheckSetup
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CareerPathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Must run before the first Firebase AI request. Does nothing if Firebase isn't configured.
        AppCheckSetup.install(this)
    }
}
