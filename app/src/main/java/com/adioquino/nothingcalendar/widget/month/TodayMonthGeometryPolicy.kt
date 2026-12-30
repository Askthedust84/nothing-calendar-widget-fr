package com.adioquino.nothingcalendar.widget.month

/**
 * Sizes for the Today + Month widget. The day number and the month title share the top margin. The
 * month spreads evenly from there down to the bottom margin; the date and the events on the other
 * side don't depend on it, so they stay in place from month to month.
 */
object TodayMonthGeometryPolicy {
    fun calculate(
        availableWidthDp: Int,
        availableHeightDp: Int,
        fontScale: Float,
        titleTextSizeSp: Float,
        lineHeights: TodayMonthLineHeights,
        weekCount: Int,
    ): TodayMonthGeometry {
        require(weekCount > 0) { "A month has at least one week" }
        val short = availableHeightDp < SHORT_HEIGHT_DP
        val paddingDp = if (short) 10 else 16
        val titleCapHeightDp = titleTextSizeSp * fontScale * CAP_HEIGHT_RATIO

        // From the middle of the title to the middle of the last week: the letters and the weeks.
        fun rowHeight(textSizeDp: Float) = (
            (availableHeightDp - paddingDp * 2 -
                (titleCapHeightDp + textSizeDp * CAP_HEIGHT_RATIO) / 2f) / (weekCount + 1)
            ).coerceAtLeast(1f)
        val approximateRowHeightDp = rowHeight(ROW_TEXT_SIZE)
        val rowTextSizeDp = minOf(
            (ROW_TEXT_SIZE + (approximateRowHeightDp - ROOMY_ROW_HEIGHT_DP) * ROW_TEXT_GROWTH)
                .coerceIn(ROW_TEXT_SIZE, MAX_ROW_TEXT_SIZE) * fontScale,
            approximateRowHeightDp * if (short) SHORT_ROW_TEXT_RATIO else ROW_TEXT_RATIO,
        )
        val rowHeightDp = rowHeight(rowTextSizeDp)

        // The grid reaches past its column so that the dates, not the cells, end on its edges.
        val dateWidthDp = rowTextSizeDp * TWO_DIGIT_WIDTH_RATIO
        fun gridOverhang(columnGapDp: Float): Float {
            val columnWidthDp = (availableWidthDp - paddingDp * 2 - columnGapDp) / 2f
            val cellWidthDp = (columnWidthDp - dateWidthDp) / (DAYS_PER_WEEK - 1)
            return ((cellWidthDp - dateWidthDp) / 2f).coerceIn(0f, paddingDp.toFloat())
        }
        val baseGapDp = if (short) 12f else 16f
        val columnGapDp = maxOf(baseGapDp, gridOverhang(baseGapDp) * 2)

        val dayTopDp = paddingDp.toFloat()
        val dayHeightDp = (availableHeightDp * DAY_HEIGHT_RATIO)
            .coerceIn(MIN_DAY_HEIGHT_DP, MAX_DAY_HEIGHT_DP)
        val listTopDp = dayTopDp + dayHeightDp + if (short) 6f else 8f
        // Only the space under the letters of the last line may reach into the bottom margin.
        val listHeightDp = availableHeightDp - paddingDp + DESCENT_DP - listTopDp
        return TodayMonthGeometry(
            paddingDp = paddingDp,
            columnGapDp = columnGapDp,
            titleTextSizeSp = titleTextSizeSp,
            titleCapHeightDp = titleCapHeightDp,
            dayTopDp = dayTopDp,
            dayHeightDp = dayHeightDp,
            listTopDp = listTopDp,
            listWidthDp = (availableWidthDp / 2f - paddingDp - columnGapDp / 2f).coerceAtLeast(0f),
            listHeightDp = listHeightDp.coerceAtLeast(0f),
            itemHeights = TodayMonthItemHeights(
                eventDp = (lineHeights.titleDp + lineHeights.timeDp).toFloat(),
                lineDp = lineHeights.titleDp.toFloat(),
                allDayDp = lineHeights.allDayDp + ALL_DAY_PADDING_DP * 2,
                overflowDp = lineHeights.timeDp.toFloat(),
            ),
            rowsTopDp = paddingDp + (titleCapHeightDp + rowHeightDp) / 2f,
            rowHeightDp = rowHeightDp,
            rowTextSizeDp = rowTextSizeDp,
            gridOverhangDp = gridOverhang(columnGapDp),
        )
    }

    /** For event titles and day headings. */
    const val EVENT_TEXT_SIZE_SP = 11f
    const val TIME_TEXT_SIZE_SP = 8.5f
    const val ALL_DAY_TEXT_SIZE_SP = 9.5f
    const val ALL_DAY_PADDING_DP = 1f
    const val CAP_HEIGHT_RATIO = 0.711f
    private const val DAYS_PER_WEEK = 7
    private const val SHORT_HEIGHT_DP = 130
    private const val DESCENT_DP = 3f
    private const val DAY_HEIGHT_RATIO = 0.155f
    private const val MIN_DAY_HEIGHT_DP = 18f
    private const val MAX_DAY_HEIGHT_DP = 40f
    private const val ROW_TEXT_SIZE = 11f
    private const val MAX_ROW_TEXT_SIZE = 14f
    private const val ROOMY_ROW_HEIGHT_DP = 22f
    private const val ROW_TEXT_GROWTH = 0.2f
    private const val ROW_TEXT_RATIO = 0.7f
    private const val SHORT_ROW_TEXT_RATIO = 0.8f
    private const val TWO_DIGIT_WIDTH_RATIO = 1.123f
}

data class TodayMonthGeometry(
    val paddingDp: Int,
    val columnGapDp: Float,
    val titleTextSizeSp: Float,
    val titleCapHeightDp: Float,
    val dayTopDp: Float,
    val dayHeightDp: Float,
    val listTopDp: Float,
    val listWidthDp: Float,
    val listHeightDp: Float,
    val itemHeights: TodayMonthItemHeights,
    val rowsTopDp: Float,
    val rowHeightDp: Float,
    val rowTextSizeDp: Float,
    val gridOverhangDp: Float,
)

data class TodayMonthLineHeights(val titleDp: Int, val timeDp: Int, val allDayDp: Int)

data class TodayMonthItemHeights(
    /** Title over start and end time. */
    val eventDp: Float,
    /** A heading, or a title with its time beside it. */
    val lineDp: Float,
    val allDayDp: Float,
    val overflowDp: Float,
)
