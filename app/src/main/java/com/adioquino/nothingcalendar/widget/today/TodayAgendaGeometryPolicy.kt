package com.adioquino.nothingcalendar.widget.today

import kotlin.math.ceil

/**
 * Sizes for the Today + Agenda widget. The date and the events share one grid of evenly spaced
 * lines. It fills the card: the capitals on the first line touch the top margin and the last line
 * sits on the bottom margin. How many lines there are depends only on widget size and text size,
 * never on the events. Lines move closer together only to open a gap above each later day.
 */
object TodayAgendaGeometryPolicy {
    fun calculate(
        availableWidthDp: Int,
        availableHeightDp: Int,
        fontScale: Float,
        lineMetrics: TodayAgendaLineMetrics? = null,
    ): TodayAgendaGeometry {
        require(availableWidthDp >= 0) { "Available width must not be negative" }
        require(availableHeightDp >= 0) { "Available height must not be negative" }
        require(fontScale > 0f) { "Font scale must be positive" }

        val narrow = isNarrow(availableWidthDp)
        val short = availableHeightDp < SHORT_HEIGHT_DP
        val paddingDp = if (short) 10 else 16
        val titleTextSizeSp = titleTextSizeSp(availableWidthDp)
        val metrics = lineMetrics ?: TodayAgendaLineMetrics(
            titleLineHeightDp = lineHeight(titleTextSizeSp, fontScale),
            secondaryLineHeightDp = lineHeight(SECONDARY_TEXT_SIZE_SP, fontScale),
        )
        val capHeightDp = titleTextSizeSp * fontScale * CAP_HEIGHT_RATIO
        // Distance from the middle of the first line to the middle of the last one.
        val spanDp = (availableHeightDp - paddingDp * 2 - capHeightDp).coerceAtLeast(0f)
        val minPitchDp = metrics.titleLineHeightDp + if (short) 3 else 5
        val lineCount = (((spanDp - MIN_GROUP_GAP_DP) / minPitchDp).toInt() + 1).coerceIn(MIN_LINES, MAX_LINES)
        val linePitchDp = (spanDp / (lineCount - 1)).coerceAtLeast(1f)

        // The day number spans the second and third lines, between the weekday and the month.
        val dayHeightDp = linePitchDp + capHeightDp
        val dateColumnWidthDp = maxOf(
            MIN_DATE_COLUMN_WIDTH_DP,
            ceil(dayHeightDp * DAY_ASPECT_RATIO).toInt(),
        )
        val columnGapDp = if (narrow) 14 else 18

        return TodayAgendaGeometry(
            narrow = narrow,
            paddingDp = paddingDp,
            titleTextSizeSp = titleTextSizeSp,
            lineMetrics = metrics,
            lineCount = lineCount,
            linePitchDp = linePitchDp,
            minPitchDp = minPitchDp.toFloat(),
            spanDp = spanDp,
            capHeightDp = capHeightDp,
            chipGapDp = if (linePitchDp < COMFORTABLE_PITCH_DP) 2 else 4,
            dateColumnWidthDp = dateColumnWidthDp,
            dayHeightDp = dayHeightDp,
            dayInsetDp = ((linePitchDp - capHeightDp) / 2f).coerceAtLeast(0f),
            showMonth = lineCount >= MIN_LINES_WITH_MONTH,
            columnGapDp = columnGapDp,
            listWidthDp = (availableWidthDp - paddingDp * 2 - dateColumnWidthDp - columnGapDp)
                .coerceAtLeast(0),
        )
    }

    /** The size of the place and conditions on Nothing's weather widget. */
    fun titleTextSizeSp(availableWidthDp: Int): Float =
        if (isNarrow(availableWidthDp)) 12.5f else 13.5f

    private fun isNarrow(widthDp: Int): Boolean = widthDp < NARROW_WIDTH_DP

    private fun lineHeight(textSizeSp: Float, fontScale: Float): Int =
        ceil(textSizeSp * fontScale * LINE_HEIGHT_RATIO).toInt().coerceAtLeast(1)

    /** The size of the weekdays on Nothing's weather widget. */
    const val SECONDARY_TEXT_SIZE_SP = 9.5f
    const val GROUP_GAP_DP = 8f
    private const val MIN_GROUP_GAP_DP = 4f
    private const val MIN_LINES = 2
    private const val MAX_LINES = 12
    private const val MIN_LINES_WITH_MONTH = 4
    private const val NARROW_WIDTH_DP = 300
    private const val SHORT_HEIGHT_DP = 130
    private const val COMFORTABLE_PITCH_DP = 22
    private const val MIN_DATE_COLUMN_WIDTH_DP = 48
    private const val DAY_ASPECT_RATIO = 11f / 7f
    private const val LINE_HEIGHT_RATIO = 1.18f
    private const val CAP_HEIGHT_RATIO = 0.711f
}

data class TodayAgendaGeometry(
    val narrow: Boolean,
    val paddingDp: Int,
    val titleTextSizeSp: Float,
    val lineMetrics: TodayAgendaLineMetrics,
    val lineCount: Int,
    val linePitchDp: Float,
    val minPitchDp: Float,
    val spanDp: Float,
    val capHeightDp: Float,
    val chipGapDp: Int,
    val dateColumnWidthDp: Int,
    val dayHeightDp: Float,
    val dayInsetDp: Float,
    val showMonth: Boolean,
    val columnGapDp: Int,
    val listWidthDp: Int,
) {
    /** Line spacing for a list with [groupGaps] extra gaps, still filling the whole height. */
    fun spacing(groupGaps: Int): TodayAgendaLineSpacing {
        val spareDp = (spanDp - minPitchDp * (lineCount - 1)).coerceAtLeast(0f)
        val gapDp = if (groupGaps == 0) {
            0f
        } else {
            minOf(TodayAgendaGeometryPolicy.GROUP_GAP_DP, spareDp / groupGaps)
        }
        val pitchDp = ((spanDp - gapDp * groupGaps) / (lineCount - 1)).coerceAtLeast(1f)
        return TodayAgendaLineSpacing(
            pitchDp = pitchDp,
            groupGapDp = gapDp,
            topDp = (paddingDp + (capHeightDp - pitchDp) / 2f).coerceAtLeast(0f),
        )
    }
}

data class TodayAgendaLineSpacing(
    val pitchDp: Float,
    val groupGapDp: Float,
    val topDp: Float,
)

data class TodayAgendaLineMetrics(
    val titleLineHeightDp: Int,
    val secondaryLineHeightDp: Int,
) {
    init {
        require(titleLineHeightDp > 0) { "Title line height must be positive" }
        require(secondaryLineHeightDp > 0) { "Secondary line height must be positive" }
    }
}
