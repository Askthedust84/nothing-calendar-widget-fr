package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Splits loaded events into today and later; the loader already applied the look-ahead. */
class TodayAgendaSelectionPolicy(
    private val zoneId: ZoneId,
) {
    fun candidates(
        occurrences: List<WidgetAgendaOccurrence>,
        now: Instant,
    ): TodayAgendaCandidates {
        val today = now.atZone(zoneId).toLocalDate()
        val eligible = occurrences
            .asSequence()
            .filter { occurrence ->
                if (occurrence.isAllDay) {
                    occurrence.endsAt.isAfter(today.atStartOfDay(ZoneOffset.UTC).toInstant())
                } else {
                    occurrence.endsAt.isAfter(now)
                }
            }
            .distinctBy(WidgetAgendaOccurrence::occurrenceId)
            .sortedWith(
                compareBy<WidgetAgendaOccurrence>(WidgetAgendaOccurrence::startsAt)
                    .thenBy(WidgetAgendaOccurrence::endsAt)
                    .thenBy(WidgetAgendaOccurrence::eventId),
            )
            .toList()
        val (todayOccurrences, futureOccurrences) = eligible.partition { occurrence ->
            occurrence.touches(today)
        }
        return TodayAgendaCandidates(
            today = todayOccurrences,
            future = futureOccurrences.filter { it.calendarDate().isAfter(today) },
        )
    }

    fun select(
        candidates: TodayAgendaCandidates,
        visibleRows: Int,
    ): List<WidgetAgendaOccurrence> {
        if (visibleRows <= 0) return emptyList()
        val selectedToday = candidates.today.take(visibleRows)
        return selectedToday + candidates.future.take(visibleRows - selectedToday.size)
    }

    private fun WidgetAgendaOccurrence.calendarDate(): LocalDate = startsAt
        .atZone(if (isAllDay) ZoneOffset.UTC else zoneId)
        .toLocalDate()

    private fun WidgetAgendaOccurrence.touches(date: LocalDate): Boolean {
        val effectiveZone = if (isAllDay) ZoneOffset.UTC else zoneId
        val startDate = startsAt.atZone(effectiveZone).toLocalDate()
        val endDate = if (endsAt.isAfter(startsAt)) {
            endsAt.minusNanos(1).atZone(effectiveZone).toLocalDate()
        } else {
            startDate
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate)
    }
}

data class TodayAgendaCandidates(
    val today: List<WidgetAgendaOccurrence>,
    val future: List<WidgetAgendaOccurrence>,
)
