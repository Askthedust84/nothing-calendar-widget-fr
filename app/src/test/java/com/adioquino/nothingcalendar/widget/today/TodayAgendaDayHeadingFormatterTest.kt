package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayAgendaDayHeadingFormatterTest {
    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun `heading is tomorrow then weekday then date`() {
        val formatter = formatter("UTC")
        assertEquals("Tomorrow", formatter.label(today.plusDays(1), today))
        assertEquals("Thursday", formatter.label(today.plusDays(2), today))
        assertEquals("Monday", formatter.label(today.plusDays(6), today))
        assertEquals("Jan 5", formatter.label(today.plusDays(7), today))
        assertEquals("Jan 15", formatter.label(LocalDate.of(2027, 1, 15), today))
    }

    @Test
    fun `timed events use the device timezone and all-day events do not shift`() {
        val formatter = formatter("America/Los_Angeles")
        assertEquals(LocalDate.of(2026, 12, 29), formatter.dateOf(event(allDay = false)))
        assertEquals(LocalDate.of(2026, 12, 30), formatter.dateOf(event(allDay = true)))
    }

    private fun formatter(zone: String) =
        TodayAgendaDayHeadingFormatter(Locale.US, ZoneId.of(zone), "Tomorrow")

    private fun event(allDay: Boolean) = WidgetAgendaOccurrence(
        eventId = 1,
        occurrenceId = "1",
        title = "Event",
        startsAt = Instant.parse("2026-12-30T00:00:00Z"),
        endsAt = Instant.parse("2026-12-31T00:00:00Z"),
        isAllDay = allDay,
        calendarColor = null,
        isOngoing = false,
    )
}
