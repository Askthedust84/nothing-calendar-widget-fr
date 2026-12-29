package com.adioquino.nothingcalendar.widget.agenda

import java.time.Instant

data class AgendaRenderModel(
    val lines: List<AgendaLineModel>,
    val hiddenEventCount: Int,
)

/** One line of the list. Every kind has the same height. */
sealed interface AgendaLineModel {
    data class Heading(val label: String) : AgendaLineModel

    data class AllDay(val events: List<AgendaRowModel>) : AgendaLineModel

    data class Event(val event: AgendaRowModel) : AgendaLineModel
}

data class AgendaRowModel(
    val eventId: Long,
    val occurrenceId: String,
    val title: String,
    val timeLabel: String,
    val calendarColor: Int?,
    val startsAt: Instant,
    val endsAt: Instant,
    val isOngoing: Boolean = false,
)
