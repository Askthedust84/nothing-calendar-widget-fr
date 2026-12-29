package com.adioquino.nothingcalendar.widget.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAgendaGeometryPolicyTest {
    @Test
    fun `line count follows height and text size`() {
        assertEquals(6, geometry(350, 164).lineCount)
        assertEquals(5, geometry(250, 110).lineCount)
        assertEquals(4, geometry(250, 110, fontScale = 1.3f).lineCount)
        assertTrue(geometry(350, 260).lineCount > geometry(350, 164).lineCount)
    }

    @Test
    fun `lines run from the top margin to the bottom margin`() = forEverySize { g, height, scale ->
        val halfCap = g.titleTextSizeSp * scale * 0.711f / 2f
        for (gaps in 0..g.lineCount / 2) {
            val s = g.spacing(gaps)
            val firstTop = s.topDp + s.pitchDp / 2f - halfCap
            val lastBottom = s.topDp + s.pitchDp * (g.lineCount - 0.5f) + s.groupGapDp * gaps + halfCap
            assertEquals(g.paddingDp.toFloat(), firstTop, 0.01f)
            assertEquals((height - g.paddingDp).toFloat(), lastBottom, 0.01f)
        }
    }

    @Test
    fun `text never overlaps the next line`() = forEverySize { g, _, _ ->
        for (gaps in 0..g.lineCount / 2) {
            assertTrue(g.spacing(gaps).pitchDp >= g.lineMetrics.titleLineHeightDp)
        }
    }

    @Test
    fun `a later day always gets some space above it`() = forEverySize { g, _, _ ->
        assertTrue(g.spacing(1).groupGapDp >= 4f)
        assertEquals(0f, g.spacing(0).groupGapDp)
    }

    @Test
    fun `day number fills exactly two lines and the month has its own`() = forEverySize { g, _, _ ->
        assertEquals(g.linePitchDp * 2, g.dayHeightDp + g.dayInsetDp * 2, 0.01f)
        assertEquals(g.lineCount >= 4, g.showMonth)
    }

    @Test
    fun `narrow widgets use smaller titles`() {
        assertEquals(12.5f, geometry(299, 182).titleTextSizeSp)
        assertEquals(13.5f, geometry(300, 182).titleTextSizeSp)
    }

    private fun forEverySize(check: (TodayAgendaGeometry, Int, Float) -> Unit) {
        for (width in listOf(180, 250, 300, 350, 420)) {
            for (height in 110..400 step 6) {
                for (scale in listOf(0.85f, 1f, 1.15f, 1.3f)) {
                    check(geometry(width, height, scale), height, scale)
                }
            }
        }
    }

    private fun geometry(widthDp: Int, heightDp: Int, fontScale: Float = 1f) =
        TodayAgendaGeometryPolicy.calculate(widthDp, heightDp, fontScale)
}
