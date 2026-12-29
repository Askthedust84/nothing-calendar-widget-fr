package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayMonthGeometryPolicyTest {
    @Test
    fun `grid always fits under the header`() {
        for (height in 110..400 step 6) for (weeks in 4..6) for (scale in listOf(0.85f, 1f, 1.3f)) {
            val g = geometry(height, weeks, scale)
            val bottom = g.paddingDp + g.headerHeightDp + g.gridGapDp + g.rowHeightDp * (weeks + 1)
            assertTrue("$height $weeks", bottom <= height - g.paddingDp + 0.01f)
            assertTrue(g.rowTextSizeDp <= g.rowHeightDp)
        }
    }

    @Test
    fun `three events reach the bottom margin at the usual size`() {
        val g = geometry(164, 5, 1f)
        val used = g.itemHeights.eventDp * 3 + g.itemHeights.gapDp * 2
        assertEquals(g.listHeightDp, used, 0.01f)
    }

    private fun geometry(height: Int, weeks: Int, scale: Float) = TodayMonthGeometryPolicy.calculate(
        availableWidthDp = 350,
        availableHeightDp = height,
        fontScale = scale,
        titleTextSizeSp = 13f,
        lineMetrics = TodayAgendaLineMetrics((16 * scale).toInt(), (13 * scale).toInt()),
        weekCount = weeks,
    )
}
