package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.today.TodayAgendaCandidates
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayMonthEventPolicyTest {
    private val heights = TodayMonthItemHeights(
        eventDp = 28f, chipDp = 19f, headingDp = 16f, overflowDp = 13f, gapDp = 8f,
    )

    @Test
    fun `three events fill the column exactly`() {
        val result = select(today = timed(3))
        assertEquals(3, result.events.size)
        assertEquals(0, result.hiddenCount)
        assertNull(result.date)
    }

    @Test
    fun `a fourth event makes room for the hidden count`() {
        val result = select(today = timed(4))
        assertEquals(2, result.events.size)
        assertEquals(2, result.hiddenCount)
    }

    @Test
    fun `all-day events come first but never push out every timed one`() {
        val result = select(today = allDay(6) + timed(2))
        assertTrue(result.events.first().isAllDay)
        assertEquals(1, result.events.count { !it.isAllDay })
        assertEquals(8, result.events.size + result.hiddenCount)
    }

    @Test
    fun `later days only show when today is over`() {
        assertNull(select(today = timed(1), future = timed(1, day = 2)).date)

        val next = select(future = timed(1, day = 5) + timed(2, day = 2))
        assertEquals(LocalDate.ofEpochDay(2), next.date)
        assertEquals(2, next.events.size)
        assertEquals(0, next.hiddenCount)
    }

    @Test
    fun `no events at all`() {
        assertEquals(TodayMonthEvents(null, emptyList(), 0), select())
    }

    @Test
    fun `items always fit and none get lost`() {
        for (height in 60..300 step 7) for (days in 0..6) for (events in 0..6) {
            if (days + events == 0) continue
            val result = select(allDay(days) + timed(events), height = height.toFloat())
            val used = result.events.sumOf { (if (it.isAllDay) 27.0 else 36.0) } - 8 +
                if (result.hiddenCount > 0) 21 else 0
            assertTrue("$height $days $events", used <= height + 0.02 || result.events.size == 1)
            assertEquals(days + events, result.events.size + result.hiddenCount)
        }
    }

    private fun select(
        today: List<WidgetAgendaOccurrence> = emptyList(),
        future: List<WidgetAgendaOccurrence> = emptyList(),
        height: Float = 100f,
    ) = TodayMonthEventPolicy.select(
        TodayAgendaCandidates(today, future), heights, height,
    ) { it.startsAt.atZone(ZoneOffset.UTC).toLocalDate() }

    private fun timed(count: Int, day: Long = 0) = List(count) { event(it, false, day) }

    private fun allDay(count: Int) = List(count) { event(it, true, 0) }

    private fun event(id: Int, allDay: Boolean, day: Long): WidgetAgendaOccurrence {
        val start = Instant.EPOCH.plus(Duration.ofDays(day))
        return WidgetAgendaOccurrence(
            eventId = id.toLong(),
            occurrenceId = "$day-$allDay-$id",
            title = "Event",
            startsAt = start,
            endsAt = start.plusSeconds(3_600),
            isAllDay = allDay,
            calendarColor = null,
            isOngoing = false,
        )
    }
}
