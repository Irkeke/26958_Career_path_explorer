package com.careerpathexplorer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Font family is the system sans-serif (Roboto on most devices) because the Figma
 * font could not be read. To switch, drop the .ttf files into res/font and replace
 * [AppFontFamily]; every style below picks it up.
 */
val AppFontFamily: FontFamily = FontFamily.SansSerif

private fun style(size: Int, line: Int, weight: FontWeight, letterSpacing: Double = 0.0) = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = letterSpacing.sp,
)

val CareerPathTypography = Typography(
    displaySmall = style(32, 40, FontWeight.Bold),          // match % on results hero
    headlineMedium = style(26, 34, FontWeight.Bold),        // screen titles (onboarding, auth)
    headlineSmall = style(22, 30, FontWeight.SemiBold),     // section titles
    titleLarge = style(20, 28, FontWeight.SemiBold),        // career title on details
    titleMedium = style(16, 24, FontWeight.SemiBold),       // card titles, quiz question
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),           // answer options, paragraphs
    bodyMedium = style(14, 20, FontWeight.Normal),          // default body
    bodySmall = style(12, 16, FontWeight.Normal),           // captions, disclaimers
    labelLarge = style(14, 20, FontWeight.SemiBold, 0.1),   // buttons
    labelMedium = style(12, 16, FontWeight.Medium, 0.4),    // chips, badges
    labelSmall = style(11, 16, FontWeight.Medium, 0.5),
)
