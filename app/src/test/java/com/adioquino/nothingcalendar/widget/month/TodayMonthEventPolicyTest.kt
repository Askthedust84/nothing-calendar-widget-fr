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
        eventDp = 23f, lineDp = 13f, allDayDp = 14f, overflowDp = 10f,
    )

    @Test
    fun `four events fill the usual size and more are counted`() {
        val four = select(today = timed(4))
        assertEquals(4, four.items.size)
        assertEquals(0, four.hiddenCount)

        val five = select(today = timed(5))
        assertEquals(3, five.items.size)
        assertEquals(2, five.hiddenCount)
    }

    @Test
    fun `the next day fills the room under two events`() {
        val next = listOf(event(1, true, 2)) + timed(2, day = 2)
        val result = select(today = timed(2), future = next + timed(1, day = 3))
        assertEquals(5, result.items.size)
        assertEquals(LocalDate.ofEpochDay(2), (result.items[2] as TodayMonthItem.Heading).date)
        assertEquals(0, result.hiddenCount)
        assertEquals(4, select(today = timed(4), future = next).items.size)
    }

    @Test
    fun `all-day events share a row only when both titles fit`() {
        fun rows(count: Int, fits: (WidgetAgendaOccurrence, WidgetAgendaOccurrence) -> Boolean) =
            select(today = allDay(count), fitOneRow = fits).items
                .filterIsInstance<TodayMonthItem.AllDay>()
                .map { row -> row.events.map { it.eventId.toInt() } }

        assertEquals(listOf(listOf(0, 1), listOf(2)), rows(3) { _, _ -> true })
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), rows(3) { _, _ -> false })
        // The first title is too long to share.
        assertEquals(listOf(listOf(0), listOf(1, 2)), rows(3) { first, _ -> first.eventId != 0L })
    }

    @Test
    fun `hidden count includes both events of a hidden row`() {
        val result = select(today = allDay(12) + timed(1), fitOneRow = { _, _ -> true })
        assertTrue(result.hiddenCount > 0)
        assertEquals(13, result.items.sumOf(::eventCount) + result.hiddenCount)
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
        val result = select(today = allDay(9) + timed(2))
        assertTrue(result.items.first() is TodayMonthItem.AllDay)
        assertEquals(1, result.items.count { it is TodayMonthItem.Event })
        assertEquals(11, result.items.size + result.hiddenCount)
    }

    @Test
    fun `once today is over the next day leads and counts what is hidden`() {
        val next = select(future = timed(1, day = 9) + timed(5, day = 2))
        assertEquals(TodayMonthItem.Heading(LocalDate.ofEpochDay(2)), next.items.first())
        assertEquals(6, next.items.size)
        assertEquals(0, next.hiddenCount)

        val busy = select(future = timed(9, day = 2))
        assertEquals(9, busy.items.size - 1 + busy.hiddenCount)
        assertTrue(busy.hiddenCount > 0)
    }

    @Test
    fun `no events at all`() {
        assertEquals(TodayMonthEvents(), select())
    }

    @Test
    fun `items always fit and none of today get lost`() {
        for (height in 60..300 step 7) for (days in 0..6) for (events in 0..6) for (pairs in listOf(true, false)) {
            if (days + events == 0) continue
            val result = select(allDay(days) + timed(events), timed(3, day = 1) + timed(3, day = 2), height.toFloat()) { _, _ -> pairs }
            val gaps = result.items.withIndex().sumOf { (index, item) ->
                val previous = result.items.getOrNull(index - 1)
                (TodayMonthEventPolicy.gapDp(previous, item, result.extraGapDp) -
                    TodayMonthEventPolicy.gapDp(previous, item)).toDouble()
            }
            val overflow = if (result.hiddenCount > 0) 13 + result.extraGapDp else 0f
            val used = TodayMonthEventPolicy.height(result.items, heights) + gaps + overflow
            assertTrue("$height $days $events", used <= height + 0.02 || result.items.size == 1)
            val today = result.items.takeWhile { it !is TodayMonthItem.Heading }
            assertEquals(days + events, today.sumOf(::eventCount) + result.hiddenCount)
        }
    }

    private fun select(
        today: List<WidgetAgendaOccurrence> = emptyList(),
        future: List<WidgetAgendaOccurrence> = emptyList(),
        height: Float = 101.5f,
        fitOneRow: (WidgetAgendaOccurrence, WidgetAgendaOccurrence) -> Boolean = { _, _ -> false },
    ) = TodayMonthEventPolicy.select(
        candidates = TodayAgendaCandidates(today, future),
        heights = heights,
        availableHeightDp = height,
        dateOf = { it.startsAt.atZone(ZoneOffset.UTC).toLocalDate() },
        fitOneRow = fitOneRow,
    )

    private fun eventCount(item: TodayMonthItem) = when (item) {
        is TodayMonthItem.Heading -> 0
        is TodayMonthItem.AllDay -> item.events.size
        is TodayMonthItem.Event -> 1
    }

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
