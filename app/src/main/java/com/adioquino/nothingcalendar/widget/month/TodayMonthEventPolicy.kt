package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.today.TodayAgendaCandidates
import java.time.LocalDate

/** Picks the events for the narrow column: today's, or the next day's once today is over. */
object TodayMonthEventPolicy {
    fun select(
        candidates: TodayAgendaCandidates,
        heights: TodayMonthItemHeights,
        availableHeightDp: Float,
        dateOf: (WidgetAgendaOccurrence) -> LocalDate,
    ): TodayMonthEvents {
        if (candidates.today.isNotEmpty()) {
            return fit(candidates.today, heights, availableHeightDp, date = null)
        }
        val nextDate = candidates.future.minOfOrNull(dateOf)
            ?: return TodayMonthEvents(date = null, events = emptyList(), hiddenCount = 0)
        return fit(
            events = candidates.future.filter { dateOf(it) == nextDate },
            heights = heights,
            availableHeightDp = availableHeightDp - heights.headingDp - heights.gapDp,
            date = nextDate,
        )
    }

    private fun fit(
        events: List<WidgetAgendaOccurrence>,
        heights: TodayMonthItemHeights,
        availableHeightDp: Float,
        date: LocalDate?,
    ): TodayMonthEvents {
        val (allDay, timed) = events.partition(WidgetAgendaOccurrence::isAllDay)
        val chip = heights.chipDp + heights.gapDp
        val event = heights.eventDp + heights.gapDp
        // Every item brings a gap; the one after the last item takes no room.
        val room = availableHeightDp + heights.gapDp + ROUNDING_DP
        if (allDay.size * chip + timed.size * event <= room) {
            return TodayMonthEvents(date, allDay + timed, hiddenCount = 0)
        }
        val shownRoom = room - heights.overflowDp - heights.gapDp
        // All-day events never push out every timed one.
        val reserved = if (timed.isEmpty()) 0f else event
        val chips = ((shownRoom - reserved) / chip).toInt().coerceIn(0, allDay.size)
        val rows = ((shownRoom - chips * chip) / event).toInt().coerceIn(0, timed.size)
        val shown = (allDay.take(chips) + timed.take(rows))
            .ifEmpty { listOf(timed.firstOrNull() ?: allDay.first()) }
        return TodayMonthEvents(date, shown, hiddenCount = events.size - shown.size)
    }

    private const val ROUNDING_DP = 0.01f
}

/** [date] is null for today, which needs no heading. */
data class TodayMonthEvents(
    val date: LocalDate?,
    val events: List<WidgetAgendaOccurrence>,
    val hiddenCount: Int,
)
