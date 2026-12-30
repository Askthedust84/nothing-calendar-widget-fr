package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshot
import com.adioquino.nothingcalendar.widget.today.TodayAgendaDayHeadingFormatter
import com.adioquino.nothingcalendar.widget.today.TodayAgendaSelectionPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaStatus
import com.adioquino.nothingcalendar.widget.today.TodayDateModel
import com.adioquino.nothingcalendar.widget.today.TodayDatePresenter
import com.adioquino.nothingcalendar.widget.today.agendaStatus
import com.adioquino.nothingcalendar.widget.today.snapshotOr
import java.time.Instant
import java.time.LocalDate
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
        lineHeights: TodayMonthLineHeights,
        fitAllDayRow: (first: String, second: String, rowWidthDp: Float) -> Boolean,
    ): TodayMonthRenderModel {
        val snapshot = state.snapshotOr(loadingSnapshot)
        val today = now.atZone(zoneId).toLocalDate()
        val grid = gridPresenter.present(today, snapshot.month.firstDayOfWeek)
        val geometry = TodayMonthGeometryPolicy.calculate(
            availableWidthDp = availableWidthDp,
            availableHeightDp = availableHeightDp,
            fontScale = fontScale,
            titleTextSizeSp = titleTextSizeSp,
            lineHeights = lineHeights,
            weekCount = grid.weeks.size,
        )
        val status = state.agendaStatus()
        val events = if (status == TodayAgendaStatus.EVENTS) {
            TodayMonthEventPolicy.select(
                candidates = selectionPolicy.candidates(snapshot.agenda.occurrences, now),
                heights = geometry.itemHeights,
                availableHeightDp = geometry.listHeightDp,
                dateOf = headingFormatter::dateOf,
                fitOneRow = { first, second ->
                    fitAllDayRow(title(first, now), title(second, now), geometry.listWidthDp)
                },
            )
        } else {
            TodayMonthEvents()
        }
        return TodayMonthRenderModel(
            date = datePresenter.present(now),
            grid = grid,
            lines = events.items.mapIndexed { index, item ->
                TodayMonthLineModel(
                    content = content(item, today, now),
                    gapDp = TodayMonthEventPolicy.gapDp(
                        events.items.getOrNull(index - 1), item, events.extraGapDp,
                    ),
                )
            },
            hiddenEventCount = events.hiddenCount,
            overflowGapDp = TodayMonthEventPolicy.ITEM_GAP_DP + events.extraGapDp,
            status = if (status == TodayAgendaStatus.EVENTS && events.items.isEmpty()) {
                TodayAgendaStatus.EMPTY
            } else {
                status
            },
            lookAheadDays = snapshot.agenda.lookAheadDays,
            geometry = geometry,
        )
    }

    private fun content(item: TodayMonthItem, today: LocalDate, now: Instant) = when (item) {
        is TodayMonthItem.Heading ->
            TodayMonthLineContent.Heading(headingFormatter.label(item.date, today))
        is TodayMonthItem.AllDay ->
            TodayMonthLineContent.AllDay(item.events.map { rowModel(it, now, timeLabel = "") })
        is TodayMonthItem.Event -> {
            val event = item.event
            val timeLabel = when {
                !item.detailed -> eventFormatter.formatTimeOnly(event, now)
                event.isOngoingAt(now) -> eventFormatter.formatEnd(event, now)
                else -> eventFormatter.formatRange(event)
            }
            TodayMonthLineContent.Event(rowModel(event, now, timeLabel), item.detailed)
        }
    }

    private fun rowModel(occurrence: WidgetAgendaOccurrence, now: Instant, timeLabel: String) =
        AgendaRowModel(
            eventId = occurrence.eventId,
            occurrenceId = occurrence.occurrenceId,
            title = title(occurrence, now),
            timeLabel = timeLabel,
            calendarColor = occurrence.calendarColor,
            startsAt = occurrence.startsAt,
            endsAt = occurrence.endsAt,
            isOngoing = !occurrence.isAllDay && occurrence.isOngoingAt(now),
        )

    private fun title(occurrence: WidgetAgendaOccurrence, now: Instant): String =
        eventFormatter.format(occurrence, now).title

    private fun WidgetAgendaOccurrence.isOngoingAt(now: Instant) =
        !startsAt.isAfter(now) && endsAt.isAfter(now)
}

data class TodayMonthRenderModel(
    val date: TodayDateModel,
    val grid: MonthGridModel,
    val lines: List<TodayMonthLineModel>,
    val hiddenEventCount: Int,
    val overflowGapDp: Float,
    val status: TodayAgendaStatus,
    val lookAheadDays: Int?,
    val geometry: TodayMonthGeometry,
)

data class TodayMonthLineModel(val content: TodayMonthLineContent, val gapDp: Float)

sealed interface TodayMonthLineContent {
    data class Heading(val label: String) : TodayMonthLineContent

    data class AllDay(val events: List<AgendaRowModel>) : TodayMonthLineContent

    /** [detailed] events show start and end below the title, others the start beside it. */
    data class Event(val event: AgendaRowModel, val detailed: Boolean) : TodayMonthLineContent
}
