package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaFormatStrings
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayAgendaTimeLabelFormatterTest {
    private val now = Instant.parse("2026-11-05T08:00:00Z")

    @Test
    fun `24-hour labels`() {
        assertEquals("14:00", label("2026-11-05T14:00:00Z"))
        assertEquals("Fri 09:00", label("2026-11-06T09:00:00Z"))
        assertEquals("Wed 09:00", label("2026-11-11T09:00:00Z"))
        assertEquals("12 Nov", label("2026-11-12T09:00:00Z"))
    }

    @Test
    fun `12-hour labels`() {
        assertEquals("2:00 PM", label("2026-11-05T14:00:00Z", use24Hour = false))
        assertEquals("Fri 9:00 AM", label("2026-11-06T09:00:00Z", use24Hour = false))
    }

    @Test
    fun `narrow widgets show only the day for later events`() {
        assertEquals("14:00", label("2026-11-05T14:00:00Z", dayOnly = true))
        assertEquals("Fri", label("2026-11-06T09:00:00Z", dayOnly = true))
    }

    @Test
    fun `all-day event on a later day shows only the day`() =
        assertEquals("Fri", label("2026-11-06T00:00:00Z", allDay = true))

    @Test
    fun `device timezone decides the day`() {
        val localNow = Instant.parse("2026-11-06T07:30:00Z")
        assertEquals(
            "Fri 00:30",
            formatter("America/Los_Angeles", true)
                .label(event("2026-11-06T08:30:00Z", false), localNow, dayOnly = false),
        )
    }

    private fun label(
        start: String,
        use24Hour: Boolean = true,
        allDay: Boolean = false,
        dayOnly: Boolean = false,
    ) = formatter("UTC", use24Hour).label(event(start, allDay), now, dayOnly)

    private fun formatter(zone: String, use24Hour: Boolean) = TodayAgendaTimeLabelFormatter(
        Locale.US,
        ZoneId.of(zone),
        AgendaEventFormatter(
            locale = Locale.US,
            zoneId = ZoneId.of(zone),
            use24HourTime = use24Hour,
            strings = AgendaFormatStrings("All day", "Now", "Untitled event"),
        ),
    )

    private fun event(start: String, allDay: Boolean) = WidgetAgendaOccurrence(
        eventId = 1,
        occurrenceId = start,
        title = "Event",
        startsAt = Instant.parse(start),
        endsAt = Instant.parse(start).plusSeconds(3_600),
        isAllDay = allDay,
        calendarColor = null,
        isOngoing = false,
    )
}
