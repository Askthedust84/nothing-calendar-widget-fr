package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence

/** Decides which events go on the fixed number of lines: today's all-day chips, then timed rows. */
object TodayAgendaLinePolicy {
    fun arrange(
        candidates: TodayAgendaCandidates,
        lineCount: Int,
        selectionPolicy: TodayAgendaSelectionPolicy,
    ): TodayAgendaArrangement {
        require(lineCount >= 0) { "Line count must not be negative" }
        val (allDay, timedToday) = candidates.today.partition(WidgetAgendaOccurrence::isAllDay)
        // Timed events today keep at least their share of lines; chips take whatever they leave.
        val maxChipLines = if (timedToday.isEmpty()) {
            lineCount
        } else {
            maxOf(minOf(MAX_CHIP_LINES, lineCount - 1), lineCount - timedToday.size)
                .coerceIn(minOf(1, lineCount), lineCount)
        }
        val chipLines = allDay.chunked(CHIPS_PER_LINE).take(maxChipLines)
        val rows = selectionPolicy.select(
            candidates.copy(today = timedToday),
            lineCount - chipLines.size,
        )
        val shownToday = chipLines.sumOf { it.size } + minOf(rows.size, timedToday.size)
        return TodayAgendaArrangement(
            allDayLines = chipLines,
            rows = rows,
            hiddenTodayCount = candidates.today.size - shownToday,
        )
    }

    const val CHIPS_PER_LINE = 2
    private const val MAX_CHIP_LINES = 2
}

data class TodayAgendaArrangement(
    val allDayLines: List<List<WidgetAgendaOccurrence>>,
    val rows: List<WidgetAgendaOccurrence>,
    val hiddenTodayCount: Int,
)
