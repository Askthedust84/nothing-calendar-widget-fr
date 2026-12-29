package com.adioquino.nothingcalendar.widget.agenda

import java.time.Instant

data class AgendaRenderModel(
    val allDayLines: List<List<AgendaRowModel>>,
    val rows: List<AgendaRowModel>,
    val hiddenEventCount: Int,
)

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
