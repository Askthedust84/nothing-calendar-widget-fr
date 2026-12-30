package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.today.TodayAgendaCandidates
import java.time.LocalDate

/**
 * Picks the events for the narrow column: today's with start and end times, then later days in the
 * room that is left, each under a heading and on one line per event. Two all-day events share a row
 * when both titles fit.
 */
object TodayMonthEventPolicy {
    fun select(
        candidates: TodayAgendaCandidates,
        heights: TodayMonthItemHeights,
        availableHeightDp: Float,
        dateOf: (WidgetAgendaOccurrence) -> LocalDate,
        fitOneRow: (WidgetAgendaOccurrence, WidgetAgendaOccurrence) -> Boolean,
    ): TodayMonthEvents {
        val items = mutableListOf<TodayMonthItem>()
        val laterDays = candidates.future.groupBy(dateOf).toSortedMap().entries.toMutableList()
        val hidden = if (candidates.today.isNotEmpty()) {
            items.addDay(
                candidates.today.toItems(detailed = true, fitOneRow), heights, availableHeightDp,
            )
        } else {
            val (date, events) = laterDays.removeFirstOrNull() ?: return TodayMonthEvents()
            items += TodayMonthItem.Heading(date)
            items.addDay(
                events.toItems(detailed = false, fitOneRow), heights, availableHeightDp,
            )
        }
        if (hidden == 0) {
            for ((date, events) in laterDays) {
                val dayItems = events.toItems(detailed = false, fitOneRow)
                val fitting = (dayItems.size downTo 1).firstOrNull { count ->
                    height(items + TodayMonthItem.Heading(date) + dayItems.take(count), heights) <=
                        availableHeightDp
                } ?: break
                items += TodayMonthItem.Heading(date)
                items += dayItems.take(fitting)
                if (fitting < dayItems.size) break
            }
        }
        val used = height(items, heights) +
            if (hidden > 0) heights.overflowDp + ITEM_GAP_DP else 0f
        // The gap under a heading stays small, which keeps it with its events.
        val stretchable = items.withIndex().count { (index, _) ->
            index > 0 && items[index - 1] !is TodayMonthItem.Heading
        } + if (hidden > 0) 1 else 0
        val extraGapDp = if (stretchable == 0) {
            0f
        } else {
            val hasHeading = items.any { it is TodayMonthItem.Heading }
            ((availableHeightDp - used) / stretchable)
                .coerceIn(0f, if (hasHeading) MAX_EXTRA_GAP_WITH_HEADING_DP else MAX_EXTRA_GAP_DP)
        }
        return TodayMonthEvents(items, hidden, extraGapDp)
    }

    /** Space above [item] when it follows [previous]. */
    fun gapDp(previous: TodayMonthItem?, item: TodayMonthItem, extraGapDp: Float = 0f): Float = when {
        previous == null -> 0f
        previous is TodayMonthItem.Heading -> HEADING_GAP_DP
        item is TodayMonthItem.Heading -> GROUP_GAP_DP + extraGapDp
        else -> ITEM_GAP_DP + extraGapDp
    }

    fun height(items: List<TodayMonthItem>, heights: TodayMonthItemHeights): Float {
        var total = 0f
        items.forEachIndexed { index, item ->
            total += gapDp(items.getOrNull(index - 1), item) + when (item) {
                is TodayMonthItem.Heading -> heights.lineDp
                is TodayMonthItem.AllDay -> heights.allDayDp
                is TodayMonthItem.Event -> if (item.detailed) heights.eventDp else heights.lineDp
            }
        }
        return total
    }

    /** Adds what fits and returns how many events don't. */
    private fun MutableList<TodayMonthItem>.addDay(
        all: List<TodayMonthItem>,
        heights: TodayMonthItemHeights,
        availableHeightDp: Float,
    ): Int {
        if (height(this + all, heights) <= availableHeightDp) {
            addAll(all)
            return 0
        }
        val room = availableHeightDp - heights.overflowDp - ITEM_GAP_DP
        val (allDay, timed) = all.partition { it is TodayMonthItem.AllDay }
        // All-day events never push out every timed one.
        val shownAllDay = (allDay.size downTo 0).firstOrNull { count ->
            height(this + allDay.take(count) + timed.take(1), heights) <= room
        } ?: 0
        val shownTimed = (timed.size downTo 0).firstOrNull { count ->
            height(this + allDay.take(shownAllDay) + timed.take(count), heights) <= room
        } ?: 0
        val shown = (allDay.take(shownAllDay) + timed.take(shownTimed))
            .ifEmpty { listOf(timed.firstOrNull() ?: allDay.first()) }
        addAll(shown)
        return all.sumOf(::eventCount) - shown.sumOf(::eventCount)
    }

    private fun List<WidgetAgendaOccurrence>.toItems(
        detailed: Boolean,
        fitOneRow: (WidgetAgendaOccurrence, WidgetAgendaOccurrence) -> Boolean,
    ): List<TodayMonthItem> {
        val (allDay, timed) = partition(WidgetAgendaOccurrence::isAllDay)
        val rows = mutableListOf<List<WidgetAgendaOccurrence>>()
        for (event in allDay) {
            val first = rows.lastOrNull()?.singleOrNull()
            if (first != null && fitOneRow(first, event)) {
                rows[rows.lastIndex] = listOf(first, event)
            } else {
                rows += listOf(event)
            }
        }
        return rows.map(TodayMonthItem::AllDay) + timed.map { TodayMonthItem.Event(it, detailed) }
    }

    private fun eventCount(item: TodayMonthItem): Int = when (item) {
        is TodayMonthItem.Heading -> 0
        is TodayMonthItem.AllDay -> item.events.size
        is TodayMonthItem.Event -> 1
    }

    const val ITEM_GAP_DP = 3f
    private const val HEADING_GAP_DP = 3f
    private const val GROUP_GAP_DP = 5f
    private const val MAX_EXTRA_GAP_DP = 7f
    private const val MAX_EXTRA_GAP_WITH_HEADING_DP = 3f
}

sealed interface TodayMonthItem {
    data class Heading(val date: LocalDate) : TodayMonthItem

    /** One row with one or two events. */
    data class AllDay(val events: List<WidgetAgendaOccurrence>) : TodayMonthItem

    data class Event(val event: WidgetAgendaOccurrence, val detailed: Boolean) : TodayMonthItem
}

/** [hiddenCount] belongs to the first day shown; later days only fill spare room. */
data class TodayMonthEvents(
    val items: List<TodayMonthItem> = emptyList(),
    val hiddenCount: Int = 0,
    val extraGapDp: Float = 0f,
)
