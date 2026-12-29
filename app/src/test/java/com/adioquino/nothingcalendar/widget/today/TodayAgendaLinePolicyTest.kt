package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAgendaLinePolicyTest {
    @Test
    fun `all-day events pair up and the odd one gets its own line`() {
        assertEquals(emptyList<Int>(), chips(arrange(allDay = 0, timed = 5)))
        assertEquals(listOf(1), chips(arrange(allDay = 1, timed = 5)))
        assertEquals(listOf(2), chips(arrange(allDay = 2, timed = 5)))
        assertEquals(listOf(2, 1), chips(arrange(allDay = 3, timed = 5)))
        assertEquals(listOf(2, 2), chips(arrange(allDay = 4, timed = 5)))
    }

    @Test
    fun `extra all-day events are counted instead of pushing out timed ones`() {
        val result = arrange(allDay = 6, timed = 4)

        assertEquals(listOf(2, 2), chips(result))
        assertEquals(2, rows(result).size)
        assertEquals(4, result.hiddenTodayCount)
    }

    @Test
    fun `all-day events use lines that timed events leave free`() {
        val oneTimed = arrange(allDay = 7, timed = 1)
        assertEquals(listOf(2, 2, 2, 1), chips(oneTimed))
        assertEquals(1, rows(oneTimed).size)
        assertEquals(0, oneTimed.hiddenTodayCount)

        val noneTimed = arrange(allDay = 11, timed = 0, future = listOf(future(1)))
        assertEquals(listOf(2, 2, 2, 2), chips(noneTimed))
        assertEquals(3, noneTimed.hiddenTodayCount)
    }

    @Test
    fun `last line shows an event unless something is hidden`() {
        assertEquals(5, rows(arrange(allDay = 0, timed = 5)).size)
        val crowded = arrange(allDay = 0, timed = 6)
        assertEquals(4, rows(crowded).size)
        assertEquals(2, crowded.hiddenTodayCount)
    }

    @Test
    fun `later days get a heading then all-day chips then timed events`() {
        val result = arrange(
            allDay = 0, timed = 1,
            future = listOf(future(1), future(1, allDay = true), future(1), future(9)),
            lines = 8,
        )

        assertEquals(
            listOf("event", "heading 1970-01-02", "chips 1", "event", "event", "heading 1970-01-10", "event"),
            describe(result),
        )
    }

    @Test
    fun `a heading is never left without an event under it`() {
        assertEquals(
            listOf("event", "event", "event"),
            describe(arrange(allDay = 0, timed = 3, future = listOf(future(1)), lines = 4)),
        )
        assertEquals(
            listOf("event", "event", "heading 1970-01-02", "event"),
            describe(arrange(allDay = 0, timed = 2, future = listOf(future(1), future(2)), lines = 4)),
        )
    }

    @Test
    fun `list starts with the next day when today is empty`() {
        val result = arrange(allDay = 0, timed = 0, future = listOf(future(2)))

        assertEquals(listOf("heading 1970-01-03", "event"), describe(result))
        assertEquals(0, result.hiddenTodayCount)
    }

    @Test
    fun `every line is used before any of today is hidden`() {
        for (lines in 2..8) for (allDay in 0..12) for (timed in 0..8) {
            val result = arrange(allDay, timed, lines = lines)
            val label = "$lines lines, $allDay all-day, $timed timed"
            val shown = chips(result).sum() + rows(result).size
            assertEquals(label, allDay + timed, shown + result.hiddenTodayCount)
            assertTrue(label, result.lines.size <= lines)
            if (result.hiddenTodayCount > 0) assertEquals(label, lines - 1, result.lines.size)
        }
    }

    private fun chips(result: TodayAgendaArrangement) =
        result.lines.filterIsInstance<TodayAgendaLine.AllDay>().map { it.events.size }

    private fun rows(result: TodayAgendaArrangement) =
        result.lines.filterIsInstance<TodayAgendaLine.Event>()

    private fun describe(result: TodayAgendaArrangement) = result.lines.map { line ->
        when (line) {
            is TodayAgendaLine.Heading -> "heading ${line.date}"
            is TodayAgendaLine.AllDay -> "chips ${line.events.size}"
            is TodayAgendaLine.Event -> "event"
        }
    }

    private fun arrange(
        allDay: Int,
        timed: Int,
        future: List<WidgetAgendaOccurrence> = emptyList(),
        lines: Int = 5,
    ) = TodayAgendaLinePolicy.arrange(
        TodayAgendaCandidates(
            today = List(allDay) { event(it, true) } + List(timed) { event(100 + it) },
            future = future,
        ),
        lineCount = lines,
        dateOf = { it.startsAt.atZone(ZoneOffset.UTC).toLocalDate() },
    )

    private fun future(day: Long, allDay: Boolean = false) =
        event(200, allDay, Instant.EPOCH.plus(Duration.ofDays(day)))

    private fun event(id: Int, allDay: Boolean = false, start: Instant = Instant.EPOCH) =
        WidgetAgendaOccurrence(
            eventId = id.toLong(),
            occurrenceId = id.toString(),
            title = "Event $id",
            startsAt = start,
            endsAt = start.plusSeconds(3_600),
            isAllDay = allDay,
            calendarColor = null,
            isOngoing = false,
        )
}
