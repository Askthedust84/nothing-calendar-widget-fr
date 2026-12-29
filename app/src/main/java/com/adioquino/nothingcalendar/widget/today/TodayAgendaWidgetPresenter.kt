package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.agenda.AgendaRenderModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaLineModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshot
import java.time.Instant
import java.time.ZoneId

class TodayAgendaWidgetPresenter(
    private val datePresenter: TodayDatePresenter,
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
        lineMetrics: TodayAgendaLineMetrics? = null,
    ): TodayAgendaRenderModel {
        val snapshot = state.snapshotOr(loadingSnapshot)
        val status = state.agendaStatus()
        val geometry = TodayAgendaGeometryPolicy.calculate(
            availableWidthDp = availableWidthDp,
            availableHeightDp = availableHeightDp,
            fontScale = fontScale,
            lineMetrics = lineMetrics,
        )
        val agenda = if (status == TodayAgendaStatus.EVENTS) {
            val arrangement = TodayAgendaLinePolicy.arrange(
                candidates = selectionPolicy.candidates(snapshot.agenda.occurrences, now),
                lineCount = geometry.lineCount,
                dateOf = headingFormatter::dateOf,
            )
            val today = now.atZone(zoneId).toLocalDate()
            AgendaRenderModel(
                lines = arrangement.lines.map { line ->
                    when (line) {
                        is TodayAgendaLine.Heading ->
                            AgendaLineModel.Heading(headingFormatter.label(line.date, today))
                        is TodayAgendaLine.AllDay ->
                            AgendaLineModel.AllDay(line.events.map { rowModel(it, now) })
                        is TodayAgendaLine.Event ->
                            AgendaLineModel.Event(rowModel(line.event, now))
                    }
                },
                hiddenEventCount = arrangement.hiddenTodayCount,
            )
        } else {
            AgendaRenderModel(lines = emptyList(), hiddenEventCount = 0)
        }
        return TodayAgendaRenderModel(
            date = datePresenter.present(now),
            agenda = agenda,
            agendaStatus = if (status == TodayAgendaStatus.EVENTS && agenda.lines.isEmpty()) {
                TodayAgendaStatus.EMPTY
            } else {
                status
            },
            lookAheadDays = snapshot.agenda.lookAheadDays,
            geometry = geometry,
        )
    }

    private fun rowModel(occurrence: WidgetAgendaOccurrence, now: Instant): AgendaRowModel {
        val ongoing = !occurrence.isAllDay &&
            !occurrence.startsAt.isAfter(now) && occurrence.endsAt.isAfter(now)
        val formatted = eventFormatter.format(occurrence, now)
        return AgendaRowModel(
            eventId = occurrence.eventId,
            occurrenceId = occurrence.occurrenceId,
            title = formatted.title,
            timeLabel = if (ongoing) {
                formatted.temporalLabel
            } else {
                eventFormatter.formatTimeOnly(occurrence, now)
            },
            calendarColor = occurrence.calendarColor,
            startsAt = occurrence.startsAt,
            endsAt = occurrence.endsAt,
            isOngoing = ongoing,
        )
    }
}

internal fun WidgetLoadState.snapshotOr(loadingSnapshot: WidgetSnapshot): WidgetSnapshot = when (this) {
    WidgetLoadState.Loading -> loadingSnapshot
    is WidgetLoadState.Ready -> snapshot
    is WidgetLoadState.NoUpcomingEvents -> snapshot
    is WidgetLoadState.PermissionDenied -> snapshot
    is WidgetLoadState.NoAvailableCalendars -> snapshot
    is WidgetLoadState.ProviderFailure -> snapshot
}

internal fun WidgetLoadState.agendaStatus(): TodayAgendaStatus = when (this) {
    WidgetLoadState.Loading -> TodayAgendaStatus.LOADING
    is WidgetLoadState.Ready -> TodayAgendaStatus.EVENTS
    is WidgetLoadState.NoUpcomingEvents -> TodayAgendaStatus.EMPTY
    is WidgetLoadState.PermissionDenied -> TodayAgendaStatus.PERMISSION_DENIED
    is WidgetLoadState.NoAvailableCalendars -> TodayAgendaStatus.NO_CALENDARS
    is WidgetLoadState.ProviderFailure -> TodayAgendaStatus.PROVIDER_FAILURE
}

data class TodayAgendaRenderModel(
    val date: TodayDateModel,
    val agenda: AgendaRenderModel,
    val agendaStatus: TodayAgendaStatus,
    val lookAheadDays: Int?,
    val geometry: TodayAgendaGeometry,
)

enum class TodayAgendaStatus {
    EVENTS,
    EMPTY,
    LOADING,
    PERMISSION_DENIED,
    NO_CALENDARS,
    PROVIDER_FAILURE,
}
