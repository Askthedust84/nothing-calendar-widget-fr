package com.adioquino.nothingcalendar.widget.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAgendaGeometryPolicyTest {
    @Test
    fun `standard 4x2 fits five lines`() = assertEquals(5, geometry(356, 182).lineCount)

    @Test
    fun `smallest size fits four lines`() = assertEquals(4, geometry(250, 110).lineCount)

    @Test
    fun `smallest size with large text drops to three lines`() =
        assertEquals(3, geometry(250, 110, fontScale = 1.3f).lineCount)

    @Test
    fun `lines and reserved overflow always fit inside the card`() {
        for (width in listOf(180, 250, 299, 300, 356, 420)) {
            for (height in 110..400 step 5) {
                for (scale in listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 2f)) {
                    val g = geometry(width, height, scale)
                    val used = g.lineCount * g.linePitchDp + g.lineMetrics.secondaryLineHeightDp
                    val label = "${width}x$height at $scale"
                    assertTrue(label, used <= height - g.paddingDp * 2)
                    assertTrue(label, g.linePitchDp >= g.lineMetrics.titleLineHeightDp)
                }
            }
        }
    }

    @Test
    fun `date labels and day number do not overlap at supported text sizes`() {
        for (height in 110..400 step 5) {
            for (scale in listOf(1f, 1.15f, 1.3f, 1.5f)) {
                val g = geometry(250, height, scale)
                val used = g.dateTopInsetDp + g.lineMetrics.dateLabelLineHeightDp * 2 + g.dayHeightDp
                assertTrue("$height at $scale", used <= height - g.paddingDp * 2)
            }
        }
    }

    @Test
    fun `narrow widgets use smaller titles`() {
        assertEquals(13f, geometry(299, 182).titleTextSizeSp)
        assertEquals(14f, geometry(300, 182).titleTextSizeSp)
    }

    private fun geometry(widthDp: Int, heightDp: Int, fontScale: Float = 1f) =
        TodayAgendaGeometryPolicy.calculate(widthDp, heightDp, fontScale)
}
