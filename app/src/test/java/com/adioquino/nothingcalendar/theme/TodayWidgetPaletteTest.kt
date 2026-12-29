package com.adioquino.nothingcalendar.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayWidgetPaletteTest {
    private val dark = TodayWidgetPalette(
        0xFF1B1B1B.toInt(), 0xFFB8B8B8.toInt(), TodayWidgetPalette.DARK_CHIP_TINT,
    )
    private val light = TodayWidgetPalette(
        0xFFF2F2F0.toInt(), 0xFF666666.toInt(), TodayWidgetPalette.LIGHT_CHIP_TINT,
    )

    @Test
    fun `chip titles stay readable on any calendar colour`() {
        val levels = listOf(0x00, 0x55, 0xAA, 0xFF)
        for (r in levels) for (g in levels) for (b in levels) {
            val color = 0xFF000000.toInt() or (r shl 16) or (g shl 8) or b
            assertTrue(contrast(0xFFFCFCFC.toInt(), dark.chipColor(color)) >= 4.5)
            assertTrue(contrast(0xFF111111.toInt(), light.chipColor(color)) >= 4.5)
        }
    }

    @Test
    fun `secondary and accent text is readable on both cards`() {
        assertTrue(contrast(0xFFF04A45.toInt(), dark.card) >= 4.5)
        assertTrue(contrast(0xFFC8141C.toInt(), light.card) >= 4.5)
        assertTrue(contrast(dark.secondaryText, dark.card) >= 4.5)
        assertTrue(contrast(light.secondaryText, light.card) >= 4.5)
    }

    @Test
    fun `missing or invisible calendar colours use the secondary text colour`() {
        assertEquals(dark.secondaryText, dark.barColor(null))
        assertEquals(dark.secondaryText, dark.barColor(0xFF000000.toInt()))
        assertEquals(light.secondaryText, light.barColor(0xFFFFFFFF.toInt()))
    }

    private fun contrast(a: Int, b: Int): Double {
        val (high, low) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }

    private fun luminance(color: Int): Double = listOf(16 to 0.2126, 8 to 0.7152, 0 to 0.0722)
        .sumOf { (shift, weight) ->
            val value = ((color shr shift) and 0xFF) / 255.0
            weight * if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
}
