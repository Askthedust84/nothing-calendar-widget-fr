package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.calendar.data.CalendarReadFailure
import com.adioquino.nothingcalendar.calendar.domain.CalendarEvent
import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaFormatStrings
import com.adioquino.nothingcalendar.widget.agenda.AgendaLineModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRenderModel
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshot
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshotFactory
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAgendaWidgetPresenterTest {
    private val now = Instant.parse("2026-11-05T12:00:00Z")
    private val eventFormatter = AgendaEventFormatter(
        locale = Locale.US,
        zoneId = ZoneId.of("UTC"),
        use24HourTime = false,
        strings = AgendaFormatStrings("All day", "Now", "Untitled event"),
    )
    private val presenter = TodayAgendaWidgetPresenter(
        datePresenter = TodayDatePresenter(Locale.US, ZoneId.of("UTC")),
        eventFormatter = eventFormatter,
        selectionPolicy = TodayAgendaSelectionPolicy(ZoneId.of("UTC")),
        headingFormatter = TodayAgendaDayHeadingFormatter(Locale.US, ZoneId.of("UTC"), "Tomorrow"),
        zoneId = ZoneId.of("UTC"),
    )

    @Test
    fun `ready agenda orders ongoing and future events and excludes completed`() {
        val completed = event(1, -2, 0)
        val ongoing = event(2, -1, 1)
        val future = event(3, 2, 3)
        val snapshot = snapshot(listOf(future, completed, ongoing))

        val result = present(WidgetLoadState.Ready(snapshot), 250)

        assertEquals(listOf(2L, 3L), result.agenda.rows().map { it.eventId })
        assertEquals("Now", result.agenda.rows().first().timeLabel)
        assertTrue(result.agenda.rows().first().isOngoing)
        assertEquals(now.plusSeconds(7_200), result.agenda.rows().last().startsAt)
    }

    @Test
    fun `timed events show their start time`() {
        val snapshot = snapshot(listOf(event(1, 1, 2)))

        val result = present(WidgetLoadState.Ready(snapshot), 250)

        assertEquals("1:00 PM", result.agenda.rows().single().timeLabel)
    }

    @Test
    fun `multi-day all-day event is a chip today`() {
        val allDay = CalendarEvent(
            eventId = 8,
            originalEventId = null,
            calendarId = 1,
            title = "Conference",
            startsAt = Instant.parse("2026-11-05T00:00:00Z"),
            endsAt = Instant.parse("2026-11-07T00:00:00Z"),
            isAllDay = true,
            eventTimeZone = "UTC",
            calendarColor = null,
        )

        val result = present(WidgetLoadState.Ready(snapshot(listOf(allDay))), 250)

        assertEquals(listOf(listOf(8L)), result.agenda.lines.filterIsInstance<AgendaLineModel.AllDay>().map { line -> line.events.map { it.eventId } })
        assertTrue(result.agenda.rows().isEmpty())
    }

    @Test
    fun `empty permission no-calendar and provider states preserve current date`() {
        val empty = snapshot(emptyList())
        val states = listOf(
            WidgetLoadState.NoUpcomingEvents(empty) to TodayAgendaStatus.EMPTY,
            WidgetLoadState.PermissionDenied(empty) to TodayAgendaStatus.PERMISSION_DENIED,
            WidgetLoadState.NoAvailableCalendars(empty) to TodayAgendaStatus.NO_CALENDARS,
            WidgetLoadState.ProviderFailure(CalendarReadFailure.PROVIDER_UNAVAILABLE, empty) to
                TodayAgendaStatus.PROVIDER_FAILURE,
        )

        states.forEach { (state, expectedStatus) ->
            val result = present(state, 250)
            assertEquals(TodayDateModel("November", "Nov", "05", "Thu"), result.date)
            assertEquals(expectedStatus, result.agendaStatus)
            assertTrue(result.agenda.rows().isEmpty())
        }
    }

    @Test
    fun `multiple widget widths calculate capacity independently`() {
        val snapshot = snapshot((1L..4L).map { event(it, it, it + 1) })

        val normal = present(WidgetLoadState.Ready(snapshot), 250)
        val compact = present(WidgetLoadState.Ready(snapshot), 220)

        assertEquals(normal.agenda.rows().size, compact.agenda.rows().size)
        assertEquals(4, compact.agenda.rows().size)
    }

    @Test
    fun `fills spare lines with later days`() {
        val state = WidgetLoadState.Ready(snapshot((1L..6L).map { event(it, it * 24, it * 24 + 1) }))
        val narrow = present(state, 250)
        val standard = present(state, 356, heightDp = 182)

        assertEquals(listOf("Tomorrow", "Saturday"), narrow.agenda.headings())
        assertEquals(listOf("Tomorrow", "Saturday", "Sunday"), standard.agenda.headings())
        assertEquals(3, standard.agenda.rows().size)
        assertEquals("12:00 PM", standard.agenda.rows().first().timeLabel)
        assertEquals(0, standard.agenda.hiddenEventCount)
    }

    @Test
    fun `hidden events never change the line positions`() {
        val few = present(WidgetLoadState.Ready(snapshot(listOf(event(1, 1, 2)))), 356, 182)
        val many = present(
            WidgetLoadState.Ready(snapshot((1L..8L).map { event(it, it, it + 1) })), 356, 182,
        )

        assertEquals(6, many.agenda.rows().size)
        assertEquals(2, many.agenda.hiddenEventCount)
        assertEquals(few.geometry, many.geometry)
    }

    private fun AgendaRenderModel.rows() =
        lines.filterIsInstance<AgendaLineModel.Event>().map { it.event }

    private fun AgendaRenderModel.headings() =
        lines.filterIsInstance<AgendaLineModel.Heading>().map { it.label }

    private fun present(state: WidgetLoadState, widthDp: Int, heightDp: Int = 110) = presenter.present(
        state = state,
        loadingSnapshot = snapshot(emptyList()),
        now = now,
        availableWidthDp = widthDp,
        availableHeightDp = heightDp,
        fontScale = 1f,
    )

    private fun snapshot(events: List<CalendarEvent>): WidgetSnapshot = WidgetSnapshotFactory.create(
        month = YearMonth.of(2026, 11),
        today = LocalDate.of(2026, 11, 5),
        firstDayOfWeek = DayOfWeek.MONDAY,
        indicators = emptyMap(),
        agendaEvents = events,
        now = now,
    )

    private fun event(id: Long, startOffsetHours: Long, endOffsetHours: Long) = CalendarEvent(
        eventId = id,
        originalEventId = null,
        calendarId = 1,
        title = "Event $id",
        startsAt = now.plusSeconds(startOffsetHours * 3_600),
        endsAt = now.plusSeconds(endOffsetHours * 3_600),
        isAllDay = false,
        eventTimeZone = "UTC",
        calendarColor = null,
    )
}
