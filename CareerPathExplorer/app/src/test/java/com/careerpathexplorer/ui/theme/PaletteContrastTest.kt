package com.careerpathexplorer.ui.theme

import com.careerpathexplorer.utils.ColorContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the accessibility of the brand palette. If someone changes a hex value in
 * Palette.kt to one that makes text unreadable, this test fails.
 */
class PaletteContrastTest {

    private val bodyTextMinimum = 4.5

    private fun assertReadable(name: String, fg: Long, bg: Long, minimum: Double = bodyTextMinimum) {
        val ratio = ColorContrast.ratio(fg, bg)
        assertTrue("$name contrast was ${"%.2f".format(ratio)}, needs $minimum", ratio >= minimum)
    }

    @Test
    fun contrastFormulaMatchesKnownExtremes() {
        assertEquals(21.0, ColorContrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, ColorContrast.ratio(0xFF6C4AB6, 0xFF6C4AB6), 0.0001)
    }

    @Test
    fun primaryButtonTextIsReadable() =
        assertReadable("white on Purple", Palette.White, Palette.Purple)

    @Test
    fun bodyTextIsReadableOnBackgroundAndSurface() {
        assertReadable("Ink on Background", Palette.Ink, Palette.Background)
        assertReadable("Ink on Surface", Palette.Ink, Palette.Surface)
        assertReadable("InkMuted on Background", Palette.InkMuted, Palette.Background)
        assertReadable("InkMuted on Surface", Palette.InkMuted, Palette.Surface)
    }

    @Test
    fun textOnPastelContainersIsReadable() {
        assertReadable("OnBabyBlue on BabyBlue", Palette.OnBabyBlue, Palette.BabyBlue)
        assertReadable("OnBabyPink on BabyPink", Palette.OnBabyPink, Palette.BabyPink)
        assertReadable("PurpleDeep on Lavender", Palette.PurpleDeep, Palette.Lavender)
        assertReadable("PurpleDeep on BabyBlue", Palette.PurpleDeep, Palette.BabyBlue)
    }

    @Test
    fun deepAccentsAreReadableAsTextOnWhite() {
        assertReadable("Purple on Surface", Palette.Purple, Palette.Surface)
        assertReadable("BlueDeep on Surface", Palette.BlueDeep, Palette.Surface)
        assertReadable("PinkDeep on Surface", Palette.PinkDeep, Palette.Surface)
    }

    @Test
    fun whiteTextOnBabyBlueIsDocumentedAsUnreadable() {
        // Design rule: never put white text on the pastel colors.
        assertTrue(ColorContrast.ratio(Palette.White, Palette.BabyBlue) < 3.0)
        assertTrue(ColorContrast.ratio(Palette.White, Palette.BabyPink) < 3.0)
    }
}
