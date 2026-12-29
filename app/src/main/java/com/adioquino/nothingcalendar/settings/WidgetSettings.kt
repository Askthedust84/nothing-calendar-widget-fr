package com.adioquino.nothingcalendar.settings

import java.time.DayOfWeek

/** What both widgets show. */
data class WidgetSettings(
    /** Null until the user picks calendars; then the ones visible in the calendar app are used. */
    val selectedCalendarIds: Set<Long>?,
    val firstDayOfWeek: DayOfWeek,
    val showUpcomingDays: Boolean = true,
    val lookAheadDays: Int = DEFAULT_LOOK_AHEAD_DAYS,
    val showAllDayEvents: Boolean = true,
) {
    init {
        require(firstDayOfWeek == DayOfWeek.MONDAY || firstDayOfWeek == DayOfWeek.SUNDAY) {
            "First day of week must be Monday or Sunday"
        }
        require(lookAheadDays in LOOK_AHEAD_OPTIONS) { "Unsupported look-ahead: $lookAheadDays" }
    }

    companion object {
        const val DEFAULT_LOOK_AHEAD_DAYS = 14
        val LOOK_AHEAD_OPTIONS = listOf(7, DEFAULT_LOOK_AHEAD_DAYS, 30)
    }
}
