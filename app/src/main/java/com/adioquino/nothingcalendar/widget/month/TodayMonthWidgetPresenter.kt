package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshot
import com.adioquino.nothingcalendar.widget.today.TodayAgendaDayHeadingFormatter
import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineMetrics
import com.adioquino.nothingcalendar.widget.today.TodayAgendaSelectionPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaStatus
import com.adioquino.nothingcalendar.widget.today.TodayDateModel
import com.adioquino.nothingcalendar.widget.today.TodayDatePresenter
import com.adioquino.nothingcalendar.widget.today.agendaStatus
import com.adioquino.nothingcalendar.widget.today.snapshotOr
import java.time.Instant
import java.time.ZoneId

class TodayMonthWidgetPresenter(
    private val datePresenter: TodayDatePresenter,
    private val gridPresenter: MonthGridPresenter,
    private val eventFormatter: AgendaEventFormatter,
    private val selectionPolicy: TodayAgendaSelectionPolicy,
    private val headingFormatter: TodayAgendaDayHeadingFormatter,
    private val zoneId: ZoneId,
) {
    fun present(
        state: WidgetLoadState,
        loadingSnapshot: WidgetSnapshot,
        now: Instant,
        availableWidthDp: Int,
        availableHeightDp: Int,
        fontScale: Float,
        titleTextSizeSp: Float,
        lineMetrics: TodayAgendaLineMetrics,
    ): TodayMonthRenderModel {
        val snapshot = state.snapshotOr(loadingSnapshot)
        val today = now.atZone(zoneId).toLocalDate()
        val grid = gridPresenter.present(today, snapshot.month.firstDayOfWeek)
        val geometry = TodayMonthGeometryPolicy.calculate(
            availableWidthDp = availableWidthDp,
            availableHeightDp = availableHeightDp,
            fontScale = fontScale,
            titleTextSizeSp = titleTextSizeSp,
            lineMetrics = lineMetrics,
            weekCount = grid.weeks.size,
        )
        val status = state.agendaStatus()
        val events = if (status == TodayAgendaStatus.EVENTS) {
            TodayMonthEventPolicy.select(
                candidates = selectionPolicy.candidates(snapshot.agenda.occurrences, now),
                heights = geometry.itemHeights,
                availableHeightDp = geometry.listHeightDp,
                dateOf = headingFormatter::dateOf,
            )
        } else {
            TodayMonthEvents(date = null, events = emptyList(), hiddenCount = 0)
        }
        return TodayMonthRenderModel(
            date = datePresenter.present(now),
            grid = grid,
            heading = events.date?.let { headingFormatter.label(it, today) },
            events = events.events.map { rowModel(it, now) },
            hiddenEventCount = events.hiddenCount,
            status = if (status == TodayAgendaStatus.EVENTS && events.events.isEmpty()) {
                TodayAgendaStatus.EMPTY
            } else {
                status
            },
            lookAheadDays = snapshot.agenda.lookAheadDays,
            geometry = geometry,
        )
    }

    private fun rowModel(occurrence: WidgetAgendaOccurrence, now: Instant): TodayMonthEventModel {
        val ongoing = !occurrence.isAllDay &&
            !occurrence.startsAt.isAfter(now) && occurrence.endsAt.isAfter(now)
        return TodayMonthEventModel(
            row = AgendaRowModel(
                eventId = occurrence.eventId,
                occurrenceId = occurrence.occurrenceId,
                title = eventFormatter.format(occurrence, now).title,
                timeLabel = when {
                    occurrence.isAllDay -> ""
                    ongoing -> eventFormatter.formatEnd(occurrence, now)
                    else -> eventFormatter.formatRange(occurrence)
                },
                calendarColor = occurrence.calendarColor,
                startsAt = occurrence.startsAt,
                endsAt = occurrence.endsAt,
                isOngoing = ongoing,
            ),
            isAllDay = occurrence.isAllDay,
        )
    }
}

data class TodayMonthRenderModel(
    val date: TodayDateModel,
    val grid: MonthGridModel,
    val heading: String?,
    val events: List<TodayMonthEventModel>,
    val hiddenEventCount: Int,
    val status: TodayAgendaStatus,
    val lookAheadDays: Int?,
    val geometry: TodayMonthGeometry,
)

data class TodayMonthEventModel(val row: AgendaRowModel, val isAllDay: Boolean)
