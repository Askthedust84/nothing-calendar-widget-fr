package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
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
        assertEquals(2, result.rows.size)
        assertEquals(4, result.hiddenTodayCount)
    }

    @Test
    fun `all-day events use lines that timed events leave free`() {
        val oneTimed = arrange(allDay = 7, timed = 1)
        assertEquals(listOf(2, 2, 2, 1), chips(oneTimed))
        assertEquals(1, oneTimed.rows.size)
        assertEquals(0, oneTimed.hiddenTodayCount)

        val noneTimed = arrange(allDay = 11, timed = 0, future = 3)
        assertEquals(listOf(2, 2, 2, 2), chips(noneTimed))
        assertEquals(3, noneTimed.hiddenTodayCount)
    }

    @Test
    fun `last line shows an event unless something is hidden`() {
        assertEquals(5, arrange(allDay = 0, timed = 5).rows.size)
        val crowded = arrange(allDay = 0, timed = 6)
        assertEquals(4, crowded.rows.size)
        assertEquals(2, crowded.hiddenTodayCount)
    }

    @Test
    fun `later days fill spare lines without counting as hidden`() {
        val result = arrange(allDay = 1, timed = 1, future = 9)

        assertEquals(4, result.rows.size)
        assertEquals(0, result.hiddenTodayCount)
    }

    @Test
    fun `all-day events on later days are rows`() {
        val result = TodayAgendaLinePolicy.arrange(
            TodayAgendaCandidates(today = emptyList(), future = listOf(event(1, allDay = true))),
            lineCount = 5,
            selectionPolicy = selection,
        )

        assertEquals(emptyList<Int>(), chips(result))
        assertEquals(1, result.rows.size)
    }

    @Test
    fun `every line is used before anything is hidden`() {
        for (lines in 2..8) for (allDay in 0..12) for (timed in 0..8) {
            val result = arrange(allDay, timed, lines = lines)
            val used = result.allDayLines.size + result.rows.size
            val label = "$lines lines, $allDay all-day, $timed timed"
            assertEquals(label, allDay + timed, result.allDayLines.sumOf { it.size } +
                result.rows.size + result.hiddenTodayCount)
            if (result.hiddenTodayCount > 0) assertEquals(label, lines - 1, used)
        }
    }

    private val selection = TodayAgendaSelectionPolicy(ZoneId.of("UTC"))

    private fun chips(result: TodayAgendaArrangement) = result.allDayLines.map { it.size }

    private fun arrange(allDay: Int, timed: Int, future: Int = 0, lines: Int = 5) =
        TodayAgendaLinePolicy.arrange(
            TodayAgendaCandidates(
                today = List(allDay) { event(it, true) } + List(timed) { event(100 + it) },
                future = List(future) { event(200 + it) },
            ),
            lineCount = lines,
            selectionPolicy = selection,
        )

    private fun event(id: Int, allDay: Boolean = false) = WidgetAgendaOccurrence(
        eventId = id.toLong(),
        occurrenceId = id.toString(),
        title = "Event $id",
        startsAt = Instant.EPOCH,
        endsAt = Instant.EPOCH.plusSeconds(3_600),
        isAllDay = allDay,
        calendarColor = null,
        isOngoing = false,
    )
}
