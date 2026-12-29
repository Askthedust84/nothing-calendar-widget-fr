package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Builds the short label at the end of a row: "14:00", "Fri 9:00 AM", "Fri" or "12 Jan". */
class TodayAgendaTimeLabelFormatter(
    private val locale: Locale,
    private val zoneId: ZoneId,
    private val eventFormatter: AgendaEventFormatter,
) {
    fun label(occurrence: WidgetAgendaOccurrence, now: Instant, dayOnly: Boolean): String {
        val today = now.atZone(zoneId).toLocalDate()
        val date = maxOf(occurrence.calendarDate(), today)
        val time = eventFormatter.formatTimeOnly(occurrence, now)
        return when {
            date == today -> time
            !date.isBefore(today.plusDays(7)) -> date.label("d MMM")
            occurrence.isAllDay || dayOnly -> date.label("EEE")
            else -> "${date.label("EEE")} $time"
        }
    }

    private fun LocalDate.label(pattern: String): String =
        format(DateTimeFormatter.ofPattern(pattern, locale))

    private fun WidgetAgendaOccurrence.calendarDate(): LocalDate = startsAt
        .atZone(if (isAllDay) ZoneOffset.UTC else zoneId)
        .toLocalDate()
}
