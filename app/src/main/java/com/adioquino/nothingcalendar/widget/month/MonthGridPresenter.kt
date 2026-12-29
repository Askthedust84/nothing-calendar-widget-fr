package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshotFactory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MonthGridPresenter(private val locale: Locale) {
    fun present(today: LocalDate, firstDayOfWeek: DayOfWeek): MonthGridModel {
        val month = YearMonth.from(today)
        val range = WidgetSnapshotFactory.visibleDateRange(month, firstDayOfWeek)
        val columns = List(WidgetSnapshotFactory.COLUMN_COUNT) { firstDayOfWeek.plus(it.toLong()) }
        return MonthGridModel(
            weekdays = columns.map { it.getDisplayName(TextStyle.NARROW_STANDALONE, locale) },
            weeks = List(range.weekCount) { week ->
                columns.mapIndexed { column, weekday ->
                    val index = week * WidgetSnapshotFactory.COLUMN_COUNT + column
                    val date = range.start.plusDays(index.toLong())
                    if (YearMonth.from(date) != month) return@mapIndexed null
                    MonthDayModel(
                        label = "%d".format(locale, date.dayOfMonth),
                        isToday = date == today,
                        isWeekend = weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.SUNDAY,
                    )
                }
            },
        )
    }
}

/** Seven columns; days outside the month are null. */
data class MonthGridModel(
    val weekdays: List<String>,
    val weeks: List<List<MonthDayModel?>>,
)

data class MonthDayModel(
    val label: String,
    val isToday: Boolean,
    val isWeekend: Boolean,
)
