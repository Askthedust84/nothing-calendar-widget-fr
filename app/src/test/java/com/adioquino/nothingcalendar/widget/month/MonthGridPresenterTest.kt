package com.adioquino.nothingcalendar.widget.month

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthGridPresenterTest {
    private val presenter = MonthGridPresenter(Locale.US)

    @Test
    fun `month starts under the right weekday`() {
        val grid = presenter.present(LocalDate.of(2026, 12, 29), DayOfWeek.SUNDAY)

        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), grid.weekdays)
        assertEquals(5, grid.weeks.size)
        assertEquals(listOf(null, null, "1", "2", "3", "4", "5"), grid.weeks.first().map { it?.label })
        assertEquals("29", grid.weeks.flatten().single { it?.isToday == true }?.label)
        assertEquals((1..31).map(Int::toString), grid.weeks.flatten().mapNotNull { it?.label })
    }

    @Test
    fun `week can start on monday`() {
        val grid = presenter.present(LocalDate.of(2027, 1, 1), DayOfWeek.MONDAY)

        assertEquals("M", grid.weekdays.first())
        assertEquals(listOf(false, false, false, false, false, true, true),
            grid.weeks[1].map { it?.isWeekend })
        assertEquals(5, grid.weeks.size)
    }

    @Test
    fun `long months can need six weeks and short ones four`() {
        assertEquals(6, presenter.present(LocalDate.of(2026, 8, 10), DayOfWeek.SUNDAY).weeks.size)
        assertEquals(4, presenter.present(LocalDate.of(2026, 2, 10), DayOfWeek.SUNDAY).weeks.size)
    }
}
