package com.careerpathexplorer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * App theme. Light only: the pastel brand palette is designed for light surfaces,
 * and dynamic color is disabled so the brand colors are never replaced by the wallpaper.
 */
@Composable
fun CareerPathTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CareerPathLightColors,
        typography = CareerPathTypography,
        shapes = CareerPathShapes,
        content = content,
    )
}
