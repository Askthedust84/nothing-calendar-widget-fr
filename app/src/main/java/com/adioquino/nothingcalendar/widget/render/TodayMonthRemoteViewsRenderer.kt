package com.adioquino.nothingcalendar.widget.render

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.month.MonthDayModel
import com.adioquino.nothingcalendar.widget.month.MonthGridModel
import com.adioquino.nothingcalendar.widget.month.TodayMonthEventModel
import com.adioquino.nothingcalendar.widget.month.TodayMonthGeometry
import com.adioquino.nothingcalendar.widget.month.TodayMonthGeometryPolicy
import com.adioquino.nothingcalendar.widget.month.TodayMonthRenderModel
import com.adioquino.nothingcalendar.widget.today.TodayAgendaStatus

class TodayMonthRemoteViewsRenderer(
    private val context: Context,
    private val textMeasurer: WidgetTextMeasurer,
    private val eventIntent: (AgendaRowModel) -> PendingIntent,
) {
    private val density = context.resources.displayMetrics.density
    private val rtl =
        context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    private val colors = CalendarColorWriter(context)

    fun render(views: RemoteViews, model: TodayMonthRenderModel) {
        val geometry = model.geometry
        val padding = px(geometry.paddingDp)
        views.setViewPadding(R.id.widget_root, padding, padding, padding, 0)
        renderHeaders(views, model)
        renderGrid(views, model.grid, geometry)
        if (model.status == TodayAgendaStatus.EVENTS) {
            renderEvents(views, model)
        } else {
            views.removeAllViews(R.id.agenda_lines)
            views.setViewVisibility(R.id.agenda_overflow, View.GONE)
            views.setViewVisibility(R.id.agenda_message, View.VISIBLE)
            views.setTextViewText(R.id.agenda_message, model.status.message(context, model.lookAheadDays))
        }
    }

    /** The day number, the weekday and the month title all stand on one baseline. */
    private fun renderHeaders(views: RemoteViews, model: TodayMonthRenderModel) {
        val geometry = model.geometry
        val font = textMeasurer.titleFont(geometry.titleTextSizeSp)
        views.setImageViewBitmap(
            R.id.today_day_image,
            DotMatrixDigits.render(
                context, model.date.day, geometry.headerHeightDp.toFloat(), minWidthDp = 0,
            ),
        )
        views.setContentDescription(R.id.today_day_image, model.date.day)
        views.setViewPadding(R.id.today_day_image, 0, 0, 0, font.descent)
        val aboveText = (px(geometry.headerHeightDp) + font.ascent).coerceAtLeast(0)
        views.setTextViewText(R.id.today_weekday, model.date.weekday)
        views.setTextViewText(R.id.today_month, model.date.month)
        for (viewId in intArrayOf(R.id.today_weekday, R.id.today_month)) {
            views.setTextViewTextSize(
                viewId, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
            )
        }
        views.setViewPadding(R.id.today_weekday, 0, aboveText, 0, 0)
        // The title starts where the first column's letter does.
        val letterWidth = textMeasurer.secondaryTextWidthPx(model.grid.weekdays.first())
        val columnWidth = geometry.columnWidthDp * density / model.grid.weekdays.size
        val inset = ((columnWidth - letterWidth) / 2f).toInt().coerceAtLeast(0)
        views.setViewPadding(
            R.id.today_month, if (rtl) 0 else inset, aboveText, if (rtl) inset else 0, 0,
        )
        // The gap is split between the two columns, which keeps them the same width.
        val halfGap = px(geometry.columnGapDp / 2f)
        views.setViewPadding(
            R.id.today_events_section, if (rtl) halfGap else 0, 0, if (rtl) 0 else halfGap, 0,
        )
        views.setViewPadding(
            R.id.month_section, if (rtl) 0 else halfGap, 0, if (rtl) halfGap else 0, 0,
        )
        views.setViewPadding(
            R.id.today_agenda_section, 0,
            (px(geometry.headerGapDp) - font.descent).coerceAtLeast(0), 0, 0,
        )
        views.setViewPadding(
            R.id.month_rows, 0, (px(geometry.gridGapDp) - font.descent).coerceAtLeast(0), 0, 0,
        )
    }

    private fun renderEvents(views: RemoteViews, model: TodayMonthRenderModel) {
        val geometry = model.geometry
        val gap = px(geometry.itemHeights.gapDp)
        views.setViewVisibility(R.id.agenda_message, View.GONE)
        views.removeAllViews(R.id.agenda_lines)
        model.heading?.let { label ->
            val heading = RemoteViews(context.packageName, R.layout.widget_today_agenda_heading)
            heading.setTextViewText(R.id.agenda_heading, label)
            heading.setTextViewTextSize(
                R.id.agenda_heading, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
            )
            heading.setViewPadding(R.id.agenda_line, 0, 0, 0, gap)
            views.addView(R.id.agenda_lines, heading)
        }
        model.events.forEachIndexed { index, event ->
            val top = if (index == 0) 0 else gap
            views.addView(
                R.id.agenda_lines,
                if (event.isAllDay) chip(event.row, top) else eventBlock(event, geometry, top),
            )
        }
        val hasOverflow = model.hiddenEventCount > 0
        views.setViewVisibility(R.id.agenda_overflow, if (hasOverflow) View.VISIBLE else View.GONE)
        if (hasOverflow) {
            views.setTextViewText(
                R.id.agenda_overflow,
                context.getString(R.string.widget_more_events, model.hiddenEventCount),
            )
            views.setViewPadding(R.id.agenda_overflow, 0, gap, 0, 0)
        }
    }

    private fun eventBlock(
        event: TodayMonthEventModel,
        geometry: TodayMonthGeometry,
        top: Int,
    ): RemoteViews {
        val row = event.row
        val views = RemoteViews(context.packageName, R.layout.widget_today_month_event)
        views.setViewPadding(R.id.agenda_line, 0, top, 0, 0)
        views.setTextViewText(R.id.agenda_title, row.title)
        views.setTextViewTextSize(
            R.id.agenda_title, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        views.setTextViewText(
            R.id.agenda_time,
            if (row.isOngoing) {
                context.getString(R.string.widget_until, row.timeLabel)
            } else {
                row.timeLabel
            },
        )
        views.setViewVisibility(R.id.agenda_now, if (row.isOngoing) View.VISIBLE else View.GONE)
        colors.setBar(views, R.id.agenda_bar, row.calendarColor)
        views.setOnClickPendingIntent(R.id.agenda_line, eventIntent(row))
        return views
    }

    private fun chip(row: AgendaRowModel, top: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_chips)
        views.setViewPadding(R.id.agenda_line, 0, top, 0, 0)
        views.setTextViewText(R.id.all_day_title_0, row.title)
        val inset = context.resources.getDimensionPixelSize(R.dimen.today_widget_chip_inset)
        val vertical = px(TodayMonthGeometryPolicy.CHIP_PADDING_DP / 2f)
        views.setViewPadding(R.id.all_day_content_0, inset, vertical, inset, vertical)
        colors.setBar(views, R.id.all_day_bar_0, row.calendarColor)
        colors.setChip(views, R.id.all_day_background_0, row.calendarColor)
        views.setOnClickPendingIntent(R.id.all_day_chip_0, eventIntent(row))
        return views
    }

    private fun renderGrid(views: RemoteViews, grid: MonthGridModel, geometry: TodayMonthGeometry) {
        views.removeAllViews(R.id.month_rows)
        val letters = gridRow(geometry, geometry.rowTextSizeDp * WEEKDAY_TEXT_RATIO)
        grid.weekdays.forEachIndexed { column, label ->
            letters.setTextViewText(CELL_IDS[column], label)
            setTextColor(letters, CELL_IDS[column], R.color.today_widget_text_secondary)
        }
        views.addView(R.id.month_rows, letters)
        grid.weeks.forEach { week ->
            val row = gridRow(geometry, geometry.rowTextSizeDp)
            week.forEachIndexed { column, day ->
                if (day != null) renderDay(row, CELL_IDS[column], day, geometry)
            }
            views.addView(R.id.month_rows, row)
        }
    }

    private fun gridRow(geometry: TodayMonthGeometry, textSizeDp: Float): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_today_month_week)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            row.setViewLayoutHeight(
                R.id.month_week, geometry.rowHeightDp, TypedValue.COMPLEX_UNIT_DIP,
            )
        } else {
            // Older versions cannot set a height, but a minimum works for the row.
            row.setInt(R.id.month_week, "setMinimumHeight", px(geometry.rowHeightDp))
        }
        CELL_IDS.forEach { row.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, textSizeDp) }
        return row
    }

    private fun renderDay(
        row: RemoteViews,
        viewId: Int,
        day: MonthDayModel,
        geometry: TodayMonthGeometry,
    ) {
        row.setTextViewText(viewId, day.label)
        // Rows too short for a circle around the number get a red number instead.
        val circle = if (day.isToday) todayCircle(geometry.rowHeightDp) else null
        setTextColor(
            row,
            viewId,
            when {
                circle != null -> R.color.today_widget_card
                day.isToday -> R.color.today_widget_accent
                day.isWeekend -> R.color.today_widget_text_secondary
                else -> R.color.today_widget_text_primary
            },
        )
        if (circle != null) row.setInt(viewId, "setBackgroundResource", circle)
    }

    private fun todayCircle(rowHeightDp: Float): Int? = when {
        rowHeightDp >= 17f -> R.drawable.today_widget_circle_large
        rowHeightDp >= 14f -> R.drawable.today_widget_circle_medium
        else -> null
    }

    private fun setTextColor(views: RemoteViews, viewId: Int, colorRes: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColor(viewId, "setTextColor", colorRes)
        } else {
            views.setTextColor(viewId, context.getColor(colorRes))
        }
    }

    private fun px(dp: Int): Int = px(dp.toFloat())

    private fun px(dp: Float): Int = Math.round(dp * density)

    private companion object {
        const val WEEKDAY_TEXT_RATIO = 0.82f
        val CELL_IDS = intArrayOf(
            R.id.month_cell_0, R.id.month_cell_1, R.id.month_cell_2, R.id.month_cell_3,
            R.id.month_cell_4, R.id.month_cell_5, R.id.month_cell_6,
        )
    }
}
