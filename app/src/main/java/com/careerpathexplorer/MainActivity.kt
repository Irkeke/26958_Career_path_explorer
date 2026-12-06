package com.careerpathexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.careerpathexplorer.navigation.AppNavHost
import com.careerpathexplorer.ui.theme.CareerPathTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. All screens are Compose destinations inside [AppNavHost].
 * Explicit Hilt form (no Gradle plugin): base class in the annotation, extends the generated class.
 */
@AndroidEntryPoint(ComponentActivity::class)
class MainActivity : Hilt_MainActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CareerPathTheme {
                AppNavHost()
            }
        }
    }
}
