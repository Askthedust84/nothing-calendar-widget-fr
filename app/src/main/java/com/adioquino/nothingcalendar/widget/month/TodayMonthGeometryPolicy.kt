package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineMetrics

/** Sizes for the Today + Month widget: a header over events on one side and a month on the other. */
object TodayMonthGeometryPolicy {
    fun calculate(
        availableWidthDp: Int,
        availableHeightDp: Int,
        fontScale: Float,
        titleTextSizeSp: Float,
        lineMetrics: TodayAgendaLineMetrics,
        weekCount: Int,
    ): TodayMonthGeometry {
        require(weekCount > 0) { "A month has at least one week" }
        val short = availableHeightDp < SHORT_HEIGHT_DP
        val paddingDp = if (short) 10 else 16
        val headerHeightDp = if (short) 16 else 22
        val headerGapDp = if (short) 6 else 10
        val gridGapDp = if (short) 4 else 6
        val columnGapDp = if (short) 12 else 16
        val contentHeightDp = (availableHeightDp - paddingDp * 2 - headerHeightDp).coerceAtLeast(0)

        val listHeightDp = (contentHeightDp - headerGapDp).coerceAtLeast(0)
        val eventHeightDp = lineMetrics.titleLineHeightDp + lineMetrics.secondaryLineHeightDp
        val eventCount =
            ((listHeightDp + MIN_ITEM_GAP_DP) / (eventHeightDp + MIN_ITEM_GAP_DP)).coerceAtLeast(1)
        val itemGapDp = if (eventCount == 1) {
            MIN_ITEM_GAP_DP.toFloat()
        } else {
            ((listHeightDp - eventHeightDp * eventCount) / (eventCount - 1f))
                .coerceIn(MIN_ITEM_GAP_DP.toFloat(), MAX_ITEM_GAP_DP)
        }

        // One row of weekday letters, then the weeks.
        val rowHeightDp = ((contentHeightDp - gridGapDp).toFloat() / (weekCount + 1))
            .coerceIn(1f, MAX_ROW_HEIGHT_DP)
        val textRatio = if (short) SHORT_ROW_TEXT_RATIO else ROW_TEXT_RATIO
        return TodayMonthGeometry(
            paddingDp = paddingDp,
            columnGapDp = columnGapDp,
            columnWidthDp = ((availableWidthDp - paddingDp * 2 - columnGapDp) / 2f)
                .coerceAtLeast(0f),
            headerHeightDp = headerHeightDp,
            headerGapDp = headerGapDp,
            gridGapDp = gridGapDp,
            titleTextSizeSp = titleTextSizeSp,
            itemHeights = TodayMonthItemHeights(
                eventDp = eventHeightDp.toFloat(),
                chipDp = lineMetrics.secondaryLineHeightDp + CHIP_PADDING_DP,
                headingDp = lineMetrics.titleLineHeightDp.toFloat(),
                overflowDp = lineMetrics.secondaryLineHeightDp.toFloat(),
                gapDp = itemGapDp,
            ),
            listHeightDp = listHeightDp.toFloat(),
            rowHeightDp = rowHeightDp,
            rowTextSizeDp = minOf(ROW_TEXT_SIZE * fontScale, rowHeightDp * textRatio),
        )
    }

    const val CHIP_PADDING_DP = 6f
    private const val SHORT_HEIGHT_DP = 130
    private const val MIN_ITEM_GAP_DP = 5
    private const val MAX_ITEM_GAP_DP = 12f
    private const val MAX_ROW_HEIGHT_DP = 28f
    private const val ROW_TEXT_SIZE = 11f
    private const val ROW_TEXT_RATIO = 0.7f
    private const val SHORT_ROW_TEXT_RATIO = 0.85f
}

data class TodayMonthGeometry(
    val paddingDp: Int,
    val columnGapDp: Int,
    val columnWidthDp: Float,
    val headerHeightDp: Int,
    val headerGapDp: Int,
    val gridGapDp: Int,
    val titleTextSizeSp: Float,
    val itemHeights: TodayMonthItemHeights,
    val listHeightDp: Float,
    val rowHeightDp: Float,
    val rowTextSizeDp: Float,
)

data class TodayMonthItemHeights(
    val eventDp: Float,
    val chipDp: Float,
    val headingDp: Float,
    val overflowDp: Float,
    val gapDp: Float,
)
