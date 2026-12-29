package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Names the day above a group of events: "Tomorrow", "Thursday", or "Jan 15" from a week out. */
class TodayAgendaDayHeadingFormatter(
    private val locale: Locale,
    private val zoneId: ZoneId,
    private val tomorrow: String,
) {
    fun label(date: LocalDate, today: LocalDate): String = when {
        date == today.plusDays(1) -> tomorrow
        date.isBefore(today.plusDays(7)) -> date.label("EEEE")
        else -> date.label("MMM d")
    }

    fun dateOf(occurrence: WidgetAgendaOccurrence): LocalDate = occurrence.startsAt
        .atZone(if (occurrence.isAllDay) ZoneOffset.UTC else zoneId)
        .toLocalDate()

    private fun LocalDate.label(pattern: String): String =
        format(DateTimeFormatter.ofPattern(pattern, locale))
            .replaceFirstChar { it.titlecase(locale) }
}
