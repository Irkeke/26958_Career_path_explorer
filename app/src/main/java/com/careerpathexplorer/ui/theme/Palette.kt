package com.careerpathexplorer.ui.theme

/**
 * Raw brand palette as ARGB longs.
 *
 * Kept free of Compose types so the values can be unit-tested on the plain JVM
 * (see PaletteContrastTest). Color.kt wraps these into Compose Colors.
 *
 * Brand direction (from the product owner): baby blue, baby pink and purple.
 * Figma tokens were not readable, so the exact hex values below are design decisions
 * documented in docs/PHASE1_DESIGN_SPEC.md. Swap them here if Figma values differ.
 *
 * Rule of thumb used throughout the app:
 *  - Purple carries actions and emphasis (buttons, progress, selected states).
 *  - Baby blue and baby pink are surfaces/containers, never text-on-white,
 *    because white text on them fails contrast.
 *  - The "Deep" variants exist so blue/pink can be used as readable text or icons.
 */
object Palette {
    // Purple family
    const val Purple = 0xFF6C4AB6          // primary action color, 6.4:1 with white
    const val PurpleDeep = 0xFF3F2A86      // headings on light surfaces, text on baby blue
    const val Lavender = 0xFFE9E1FF        // primary container, selected answer background

    // Baby blue family
    const val BabyBlue = 0xFFA7D8F5        // secondary container, cards, chips
    const val BlueDeep = 0xFF2A73A3        // blue as text or icon on white
    const val OnBabyBlue = 0xFF173B52      // text placed on BabyBlue

    // Baby pink family
    const val BabyPink = 0xFFF8C8DC        // tertiary container, favourites, highlights
    const val PinkDeep = 0xFFB8487A        // pink as text or icon (heart) on white
    const val OnBabyPink = 0xFF5A1F38      // text placed on BabyPink

    // Neutrals
    const val Background = 0xFFFBF9FF      // lavender-tinted off-white
    const val Surface = 0xFFFFFFFF
    const val SurfaceVariant = 0xFFF3EFFA
    const val Ink = 0xFF2B2340             // primary text
    const val InkMuted = 0xFF6E6880        // secondary text, 5:1 on Background
    const val Outline = 0xFFD9D3E6
    const val White = 0xFFFFFFFF

    // Status
    const val Error = 0xFFB3261E
    const val ErrorContainer = 0xFFF9DEDC
    const val Success = 0xFF2E7D5B
    const val SuccessContainer = 0xFFD7F2E4
}
