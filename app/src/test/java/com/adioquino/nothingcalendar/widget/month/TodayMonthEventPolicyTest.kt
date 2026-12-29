package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.today.TodayAgendaCandidates
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayMonthEventPolicyTest {
    // The usual 350x164dp widget.
    private val heights = TodayMonthItemHeights(
        eventDp = 29f, lineDp = 16f, chipDp = 19f, overflowDp = 13f,
    )

    @Test
    fun `two events fill the usual size and a third is counted`() {
        val two = select(today = timed(2))
        assertEquals(2, two.items.size)
        assertEquals(0, two.hiddenCount)

        val three = select(today = timed(3))
        assertEquals(2, three.items.size)
        assertEquals(1, three.hiddenCount)
    }

    @Test
    fun `the next day fills the room under one event`() {
        for (next in listOf(timed(1, day = 2), listOf(event(1, true, 2)))) {
            val result = select(today = timed(1), future = next + timed(1, day = 3))
            assertEquals(3, result.items.size)
            assertEquals(LocalDate.ofEpochDay(2), (result.items[1] as TodayMonthItem.Heading).date)
            assertEquals(0, result.hiddenCount)
        }
        assertEquals(2, select(today = timed(2), future = timed(1, day = 2)).items.size)
    }

    @Test
    fun `only today's events show their end`() {
        val result = select(today = timed(1), future = timed(1, day = 1))
        assertEquals(listOf(true, false), result.items.filterIsInstance<TodayMonthItem.Event>().map { it.detailed })
    }

    @Test
    fun `later days never appear while events of today are hidden`() {
        for (height in 60..300 step 7) {
            val result = select(timed(6), timed(3, day = 1), height.toFloat())
            if (result.hiddenCount > 0) {
                assertTrue(result.items.none { it is TodayMonthItem.Heading })
            }
        }
    }

    @Test
    fun `all-day events come first but never push out every timed one`() {
        val result = select(today = allDay(6) + timed(2))
        assertTrue(result.items.first() is TodayMonthItem.AllDay)
        assertEquals(1, result.items.count { it is TodayMonthItem.Event })
        assertEquals(8, result.items.size + result.hiddenCount)
    }

    @Test
    fun `once today is over the next day leads and counts what is hidden`() {
        val next = select(future = timed(1, day = 5) + timed(3, day = 2))
        assertEquals(TodayMonthItem.Heading(LocalDate.ofEpochDay(2)), next.items.first())
        assertEquals(4, next.items.size)
        assertEquals(0, next.hiddenCount)

        val busy = select(future = timed(5, day = 2))
        assertEquals(5, busy.items.size - 1 + busy.hiddenCount)
        assertTrue(busy.hiddenCount > 0)
    }

    @Test
    fun `no events at all`() {
        assertEquals(TodayMonthEvents(), select())
    }

    @Test
    fun `items always fit and none of today get lost`() {
        for (height in 60..300 step 7) for (days in 0..6) for (events in 0..6) {
            if (days + events == 0) continue
            val result = select(allDay(days) + timed(events), timed(3, day = 1) + timed(3, day = 2), height.toFloat())
            val gaps = result.items.withIndex().sumOf { (index, item) ->
                val previous = result.items.getOrNull(index - 1)
                (TodayMonthEventPolicy.gapDp(previous, item, result.extraGapDp) -
                    TodayMonthEventPolicy.gapDp(previous, item)).toDouble()
            }
            val overflow = if (result.hiddenCount > 0) 18 + result.extraGapDp else 0f
            val used = TodayMonthEventPolicy.height(result.items, heights) + gaps + overflow
            assertTrue("$height $days $events", used <= height + 0.02 || result.items.size == 1)
            val today = result.items.takeWhile { it !is TodayMonthItem.Heading }
            assertEquals(days + events, today.size + result.hiddenCount)
        }
    }

    private fun select(
        today: List<WidgetAgendaOccurrence> = emptyList(),
        future: List<WidgetAgendaOccurrence> = emptyList(),
        height: Float = 81f,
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
