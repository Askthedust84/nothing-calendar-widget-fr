package com.adioquino.nothingcalendar.widget.presentation

import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/** The calendar only supports weeks that start on Sunday or Monday. */
internal fun localeFirstDayOfWeek(): DayOfWeek = when (
    WeekFields.of(Locale.getDefault()).firstDayOfWeek
) {
    DayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
    else -> DayOfWeek.MONDAY
}
