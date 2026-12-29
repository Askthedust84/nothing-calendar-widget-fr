package com.adioquino.nothingcalendar.calendar.domain

object CalendarSelectionResolver {
    fun resolve(
        calendars: List<DeviceCalendar>,
        persistedSelection: Set<Long>?,
    ): Set<Long> {
        val availableIds = calendars.mapTo(mutableSetOf(), DeviceCalendar::id)
        return persistedSelection
            ?.intersect(availableIds)
            ?: calendars
                .asSequence()
                .filter { it.isVisible && it.syncEvents }
                .map(DeviceCalendar::id)
                .toSet()
    }

    /** The selection to store after switching one calendar; null when it is the default again. */
    fun withCalendar(
        calendars: List<DeviceCalendar>,
        persistedSelection: Set<Long>?,
        calendarId: Long,
        selected: Boolean,
    ): Set<Long>? {
        val current = resolve(calendars, persistedSelection)
        val updated = if (selected) current + calendarId else current - calendarId
        return updated.takeIf { it != resolve(calendars, persistedSelection = null) }
    }
}
