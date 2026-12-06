package com.careerpathexplorer.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Purple = Color(Palette.Purple)
val PurpleDeep = Color(Palette.PurpleDeep)
val Lavender = Color(Palette.Lavender)
val BabyBlue = Color(Palette.BabyBlue)
val BlueDeep = Color(Palette.BlueDeep)
val OnBabyBlue = Color(Palette.OnBabyBlue)
val BabyPink = Color(Palette.BabyPink)
val PinkDeep = Color(Palette.PinkDeep)
val OnBabyPink = Color(Palette.OnBabyPink)
val AppBackground = Color(Palette.Background)
val AppSurface = Color(Palette.Surface)
val AppSurfaceVariant = Color(Palette.SurfaceVariant)
val Ink = Color(Palette.Ink)
val InkMuted = Color(Palette.InkMuted)
val AppOutline = Color(Palette.Outline)
val AppError = Color(Palette.Error)
val AppErrorContainer = Color(Palette.ErrorContainer)
val Success = Color(Palette.Success)
val SuccessContainer = Color(Palette.SuccessContainer)

/** Material 3 roles mapped onto the brand palette. */
internal val CareerPathLightColors = lightColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = Lavender,
    onPrimaryContainer = PurpleDeep,
    inversePrimary = Lavender,

    secondary = BlueDeep,
    onSecondary = Color.White,
    secondaryContainer = BabyBlue,
    onSecondaryContainer = OnBabyBlue,

    tertiary = PinkDeep,
    onTertiary = Color.White,
    tertiaryContainer = BabyPink,
    onTertiaryContainer = OnBabyPink,

    background = AppBackground,
    onBackground = Ink,
    surface = AppSurface,
    onSurface = Ink,
    surfaceVariant = AppSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceTint = Purple,
    outline = AppOutline,
    outlineVariant = AppOutline,

    error = AppError,
    onError = Color.White,
    errorContainer = AppErrorContainer,
    onErrorContainer = AppError,
)

/** Brand gradients used on onboarding, auth headers and the results hero card. */
object BrandGradients {
    /** Baby blue to baby pink: soft hero backgrounds behind dark text. */
    val Soft: Brush = Brush.linearGradient(listOf(BabyBlue, BabyPink))

    /** Baby blue through lavender to baby pink: full-screen onboarding background. */
    val Dreamy: Brush = Brush.verticalGradient(listOf(BabyBlue, Lavender, BabyPink))

    /** Purple to deep purple: high-emphasis cards carrying white text. */
    val Bold: Brush = Brush.linearGradient(listOf(Purple, PurpleDeep))
}
