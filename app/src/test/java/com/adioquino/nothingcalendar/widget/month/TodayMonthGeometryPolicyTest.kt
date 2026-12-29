package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayMonthGeometryPolicyTest {
    @Test
    fun `month runs from the top margin to the bottom margin`() {
        for (height in 110..400 step 6) for (weeks in 4..6) for (scale in listOf(0.85f, 1f, 1.3f)) {
            val g = geometry(height, weeks, scale)
            val name = "$height $weeks $scale"
            // The title and the rows are evenly spaced.
            val titleMiddle = g.paddingDp + g.titleCapHeightDp / 2f
            assertEquals(name, titleMiddle + g.rowHeightDp / 2f, g.rowsTopDp, 0.01f)
            val lastDateBottom = g.rowsTopDp + g.rowHeightDp * (weeks + 0.5f) +
                g.rowTextSizeDp * TodayMonthGeometryPolicy.CAP_HEIGHT_RATIO / 2f
            assertEquals(name, (height - g.paddingDp).toFloat(), lastDateBottom, 0.01f)
            assertTrue(name, g.rowTextSizeDp <= g.rowHeightDp)
        }
    }

    @Test
    fun `date and events stay in place from month to month`() {
        for (height in 110..400 step 6) {
            val positions = (4..6).map { weeks ->
                geometry(height, weeks, 1f).let { listOf(it.dayTopDp, it.dayHeightDp, it.listTopDp) }
            }
            assertEquals(1, positions.distinct().size)
        }
    }

    @Test
    fun `usual size has room for two events and the hidden count`() {
        val g = geometry(164, 5, 1f)
        val needed = g.itemHeights.eventDp * 2 + g.itemHeights.overflowDp +
            TodayMonthEventPolicy.ITEM_GAP_DP * 2
        assertTrue("${g.listHeightDp} < $needed", g.listHeightDp >= needed)
    }

    @Test
    fun `grid never reaches past the card or into the events`() {
        for (width in 250..700 step 10) {
            val g = geometry(164, 5, 1f, width)
            assertTrue("$width", g.gridOverhangDp <= g.paddingDp)
            assertTrue("$width", g.gridOverhangDp * 2 <= g.columnGapDp + 0.01f)
        }
    }

    private fun geometry(height: Int, weeks: Int, scale: Float, width: Int = 350) = TodayMonthGeometryPolicy.calculate(
        availableWidthDp = width,
        availableHeightDp = height,
        fontScale = scale,
        titleTextSizeSp = 13.5f,
        lineMetrics = TodayAgendaLineMetrics((16 * scale).toInt(), (12 * scale).toInt()),
        weekCount = weeks,
    )
}
