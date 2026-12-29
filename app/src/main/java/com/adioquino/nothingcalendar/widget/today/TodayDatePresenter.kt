package com.adioquino.nothingcalendar.widget.today

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayDatePresenter(
    private val locale: Locale,
    private val zoneId: ZoneId,
) {
    fun present(instant: Instant): TodayDateModel {
        val date = instant.atZone(zoneId).toLocalDate()
        return TodayDateModel(
            month = date.label("LLLL"),
            shortMonth = date.label("LLL"),
            // Always ASCII digits: the day is drawn from dot patterns, not a font.
            day = date.dayOfMonth.toString().padStart(2, '0'),
            weekday = date.label("EEE"),
        )
    }

    private fun LocalDate.label(pattern: String): String =
        format(DateTimeFormatter.ofPattern(pattern, locale))
            .replaceFirstChar { it.titlecase(locale) }
}

data class TodayDateModel(
    val month: String,
    val shortMonth: String,
    val day: String,
    val weekday: String,
)
