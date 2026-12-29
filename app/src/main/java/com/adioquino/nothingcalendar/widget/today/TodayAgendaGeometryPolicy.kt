package com.adioquino.nothingcalendar.widget.today

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Sizes for the Today + Agenda widget. Everything here depends only on widget size and text size,
 * never on the events, so rows stay in the same place whatever the calendar holds.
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
        val paddingDp = if (availableHeightDp < SHORT_HEIGHT_DP) 10 else 16
        val titleTextSizeSp = titleTextSizeSp(availableWidthDp)
        val metrics = lineMetrics ?: TodayAgendaLineMetrics(
            titleLineHeightDp = lineHeight(titleTextSizeSp, fontScale),
            secondaryLineHeightDp = lineHeight(SECONDARY_TEXT_SIZE_SP, fontScale),
            dateLabelLineHeightDp = lineHeight(DATE_LABEL_TEXT_SIZE_SP, fontScale),
        )
        val innerHeightDp = (availableHeightDp - paddingDp * 2).coerceAtLeast(0)
        // The "+N more" line is always reserved, so rows do not move when it appears.
        val linesHeightDp = (innerHeightDp - metrics.secondaryLineHeightDp).coerceAtLeast(0)
        val lineCount = (linesHeightDp / (metrics.titleLineHeightDp + MIN_LINE_GAP_DP))
            .coerceIn(1, MAX_LINES)
        val linePitchDp = minOf((MAX_LINE_PITCH_DP * fontScale).roundToInt(), linesHeightDp / lineCount)
            .coerceAtLeast(1)

        val dateColumnWidthDp = if (narrow) 56 else 80
        val columnGapDp = if (narrow) 7 else 10
        val dateTopInsetDp = ((linePitchDp - metrics.dateLabelLineHeightDp) / 2).coerceAtLeast(0)
        val dayHeightDp = minOf(
            if (narrow) 35 else 50,
            innerHeightDp - dateTopInsetDp - metrics.dateLabelLineHeightDp * 2 - MIN_LINE_GAP_DP,
        ).coerceAtLeast(MIN_DAY_HEIGHT_DP)

        return TodayAgendaGeometry(
            narrow = narrow,
            paddingDp = paddingDp,
            titleTextSizeSp = titleTextSizeSp,
            lineMetrics = metrics,
            lineCount = lineCount,
            linePitchDp = linePitchDp,
            chipGapDp = if (linePitchDp < COMFORTABLE_PITCH_DP) 2 else 4,
            dateColumnWidthDp = dateColumnWidthDp,
            dateTopInsetDp = dateTopInsetDp,
            dayHeightDp = dayHeightDp,
            columnGapDp = columnGapDp,
            listWidthDp = (availableWidthDp - paddingDp * 2 - dateColumnWidthDp - columnGapDp)
                .coerceAtLeast(0),
        )
    }

    fun titleTextSizeSp(availableWidthDp: Int): Float = if (isNarrow(availableWidthDp)) 13f else 14f

    private fun isNarrow(widthDp: Int): Boolean = widthDp < NARROW_WIDTH_DP

    private fun lineHeight(textSizeSp: Float, fontScale: Float): Int =
        ceil(textSizeSp * fontScale * LINE_HEIGHT_RATIO).toInt().coerceAtLeast(1)

    const val MAX_LINES = 5
    const val SECONDARY_TEXT_SIZE_SP = 12f
    const val DATE_LABEL_TEXT_SIZE_SP = 13f
    private const val NARROW_WIDTH_DP = 300
    private const val SHORT_HEIGHT_DP = 130
    private const val MIN_LINE_GAP_DP = 2
    private const val MAX_LINE_PITCH_DP = 31
    private const val COMFORTABLE_PITCH_DP = 22
    private const val MIN_DAY_HEIGHT_DP = 14
    private const val LINE_HEIGHT_RATIO = 1.18f
}

data class TodayAgendaGeometry(
    val narrow: Boolean,
    val paddingDp: Int,
    val titleTextSizeSp: Float,
    val lineMetrics: TodayAgendaLineMetrics,
    val lineCount: Int,
    val linePitchDp: Int,
    val chipGapDp: Int,
    val dateColumnWidthDp: Int,
    val dateTopInsetDp: Int,
    val dayHeightDp: Int,
    val columnGapDp: Int,
    val listWidthDp: Int,
)

data class TodayAgendaLineMetrics(
    val titleLineHeightDp: Int,
    val secondaryLineHeightDp: Int,
    val dateLabelLineHeightDp: Int,
) {
    init {
        require(titleLineHeightDp > 0) { "Title line height must be positive" }
        require(secondaryLineHeightDp > 0) { "Secondary line height must be positive" }
        require(dateLabelLineHeightDp > 0) { "Date label line height must be positive" }
    }
}
