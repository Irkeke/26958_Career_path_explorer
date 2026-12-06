package com.careerpathexplorer.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

/**
 * Saves a PNG of the current screen as test evidence.
 *
 * Preferred location is the "additional test output" folder that the Android Gradle Plugin
 * copies to app/build/outputs/connected_android_test_additional_output after the run.
 * Falls back to the app's external files folder (pulled with adb in CI).
 */
object Screenshots {

    fun capture(rule: ComposeTestRule, name: String) {
        rule.waitForIdle()
        runCatching {
            // Dialogs are separate windows; the last root is the one on top.
            val bitmap = rule.onAllNodes(isRoot()).onLast().captureToImage().asAndroidBitmap()
            val file = File(outputDir(), "$name.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // A failed screenshot must never fail the functional test itself.
    }

    private fun outputDir(): File {
        val args = InstrumentationRegistry.getArguments()
        val additional = args.getString("additionalTestOutputDir")
        val dir = if (additional != null) {
            File(additional, "screenshots")
        } else {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            File(context.getExternalFilesDir(null), "screenshots")
        }
        dir.mkdirs()
        return dir
    }
}
