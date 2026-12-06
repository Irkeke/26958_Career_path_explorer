package com.careerpathexplorer.utils

import kotlin.math.pow

/**
 * WCAG 2.x contrast ratio between two opaque ARGB colors.
 * 4.5 is the minimum for body text, 3.0 for large text and icons.
 */
object ColorContrast {

    fun ratio(argbA: Long, argbB: Long): Double {
        val la = relativeLuminance(argbA)
        val lb = relativeLuminance(argbB)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun relativeLuminance(argb: Long): Double {
        val r = channel(argb shr 16)
        val g = channel(argb shr 8)
        val b = channel(argb)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun channel(shifted: Long): Double {
        val c = (shifted and 0xFF).toDouble() / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}
