package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.LocalDate

/**
 * Puts events on a fixed number of lines. Today comes first, without a heading because the date is
 * already on the widget. Each later day gets a heading, then all-day chips, then timed events.
 */
object TodayAgendaLinePolicy {
    fun arrange(
        candidates: TodayAgendaCandidates,
        lineCount: Int,
        dateOf: (WidgetAgendaOccurrence) -> LocalDate,
    ): TodayAgendaArrangement {
        require(lineCount >= 2) { "Need a line for events and one for the hidden count" }
        val today = todayLines(candidates.today, lineCount)
        val hidden = candidates.today.size - today.sumOf(::eventCount)
        if (hidden > 0) {
            // Give up the last line for "+N more".
            val shorter = todayLines(candidates.today, lineCount - 1)
            return TodayAgendaArrangement(
                shorter, candidates.today.size - shorter.sumOf(::eventCount),
            )
        }
        val lines = today.toMutableList()
        for ((date, events) in candidates.future.groupBy(dateOf).toSortedMap()) {
            // A heading needs at least one line under it.
            if (lineCount - lines.size < 2) break
            lines += TodayAgendaLine.Heading(date)
            lines += dayLines(events).take(lineCount - lines.size)
        }
        return TodayAgendaArrangement(lines, hiddenTodayCount = 0)
    }

    private fun todayLines(events: List<WidgetAgendaOccurrence>, lineCount: Int): List<TodayAgendaLine> {
        val (allDay, timed) = events.partition(WidgetAgendaOccurrence::isAllDay)
        // Timed events keep at least their share of lines; chips take whatever they leave.
        val maxChipLines = if (timed.isEmpty()) {
            lineCount
        } else {
            maxOf(minOf(MAX_CHIP_LINES, lineCount - 1), lineCount - timed.size)
                .coerceIn(minOf(1, lineCount), lineCount)
        }
        val chips = chipLines(allDay).take(maxChipLines)
        return chips + timed.take(lineCount - chips.size).map(TodayAgendaLine::Event)
    }

    private fun dayLines(events: List<WidgetAgendaOccurrence>): List<TodayAgendaLine> {
        val (allDay, timed) = events.partition(WidgetAgendaOccurrence::isAllDay)
        return chipLines(allDay) + timed.map(TodayAgendaLine::Event)
    }

    private fun chipLines(allDay: List<WidgetAgendaOccurrence>) =
        allDay.chunked(CHIPS_PER_LINE).map(TodayAgendaLine::AllDay)

    private fun eventCount(line: TodayAgendaLine): Int = when (line) {
        is TodayAgendaLine.Heading -> 0
        is TodayAgendaLine.AllDay -> line.events.size
        is TodayAgendaLine.Event -> 1
    }

    private const val CHIPS_PER_LINE = 2
    private const val MAX_CHIP_LINES = 2
}

sealed interface TodayAgendaLine {
    data class Heading(val date: LocalDate) : TodayAgendaLine

    data class AllDay(val events: List<WidgetAgendaOccurrence>) : TodayAgendaLine

    data class Event(val event: WidgetAgendaOccurrence) : TodayAgendaLine
}

data class TodayAgendaArrangement(
    val lines: List<TodayAgendaLine>,
    val hiddenTodayCount: Int,
)
