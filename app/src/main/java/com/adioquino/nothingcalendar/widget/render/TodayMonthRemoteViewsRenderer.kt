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
import com.adioquino.nothingcalendar.widget.month.TodayMonthGeometry
import com.adioquino.nothingcalendar.widget.month.TodayMonthGeometryPolicy
import com.adioquino.nothingcalendar.widget.month.TodayMonthLineContent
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

    /** Capitals of the weekday and the month title both start on the top margin. */
    private fun renderHeaders(views: RemoteViews, model: TodayMonthRenderModel) {
        val geometry = model.geometry
        val font = textMeasurer.titleFont(geometry.titleTextSizeSp)
        val baseline = px(geometry.paddingDp + geometry.titleCapHeightDp)
        val titleTop = (baseline + font.ascent).coerceAtLeast(0)
        val titleBottom = titleTop - font.ascent + font.descent
        views.setTextViewText(R.id.today_weekday, model.date.weekday)
        views.setTextViewText(R.id.today_month, model.date.month)
        for (viewId in intArrayOf(R.id.today_weekday, R.id.today_month)) {
            views.setTextViewTextSize(
                viewId, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
            )
        }
        views.setImageViewBitmap(
            R.id.today_day_image,
            DotMatrixDigits.render(context, model.date.day, geometry.dayHeightDp, minWidthDp = 0),
        )
        views.setContentDescription(R.id.today_day_image, model.date.day)

        val padding = px(geometry.paddingDp)
        val halfGap = px(geometry.columnGapDp / 2f)
        val overhang = px(geometry.gridOverhangDp)
        setPadding(views, R.id.widget_root, 0, 0, 0)
        setPadding(views, R.id.today_events_section, padding, 0, halfGap)
        setPadding(views, R.id.today_weekday, 0, titleTop, 0)
        val dayTop = px(geometry.dayTopDp)
        val dayBottom = dayTop + px(geometry.dayHeightDp)
        setPadding(views, R.id.today_day_image, 0, (dayTop - titleBottom).coerceAtLeast(0), 0)
        setPadding(views, R.id.today_agenda_section, 0, px(geometry.listTopDp) - dayBottom, 0)
        setPadding(
            views, R.id.month_section,
            (halfGap - overhang).coerceAtLeast(0), 0, (padding - overhang).coerceAtLeast(0),
        )
        setPadding(views, R.id.today_month, overhang, titleTop, 0)
        setPadding(
            views, R.id.month_rows, 0, (px(geometry.rowsTopDp) - titleBottom).coerceAtLeast(0), 0,
        )
    }

    private fun setPadding(views: RemoteViews, viewId: Int, start: Int, top: Int, end: Int) =
        views.setViewPadding(viewId, if (rtl) end else start, top, if (rtl) start else end, 0)

    private fun renderEvents(views: RemoteViews, model: TodayMonthRenderModel) {
        views.setViewVisibility(R.id.agenda_message, View.GONE)
        views.removeAllViews(R.id.agenda_lines)
        model.lines.forEach { line ->
            val top = px(line.gapDp)
            views.addView(
                R.id.agenda_lines,
                when (val content = line.content) {
                    is TodayMonthLineContent.Heading -> heading(content.label, model.geometry, top)
                    is TodayMonthLineContent.AllDay -> chip(content.event, model.geometry, top)
                    is TodayMonthLineContent.Event -> event(content, model.geometry, top)
                },
            )
        }
        val hasOverflow = model.hiddenEventCount > 0
        views.setViewVisibility(R.id.agenda_overflow, if (hasOverflow) View.VISIBLE else View.GONE)
        if (hasOverflow) {
            views.setTextViewText(
                R.id.agenda_overflow,
                context.getString(R.string.widget_more_events, model.hiddenEventCount),
            )
            setPadding(views, R.id.agenda_overflow, 0, px(model.overflowGapDp), 0)
        }
    }

    private fun heading(label: String, geometry: TodayMonthGeometry, top: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_heading)
        views.setViewPadding(R.id.agenda_line, 0, top, 0, 0)
        views.setTextViewText(R.id.agenda_heading, label)
        views.setTextViewTextSize(
            R.id.agenda_heading, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        return views
    }

    private fun event(
        content: TodayMonthLineContent.Event,
        geometry: TodayMonthGeometry,
        top: Int,
    ): RemoteViews {
        val row = content.event
        val layout = if (content.detailed) {
            R.layout.widget_today_month_event
        } else {
            R.layout.widget_today_agenda_row
        }
        val views = RemoteViews(context.packageName, layout)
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

    private fun chip(row: AgendaRowModel, geometry: TodayMonthGeometry, top: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_chips)
        views.setViewPadding(R.id.agenda_line, 0, top, 0, 0)
        views.setTextViewText(R.id.all_day_title_0, row.title)
        views.setTextViewTextSize(
            R.id.all_day_title_0, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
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
        val circle = if (day.isToday) todayCircle(geometry) else null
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

    private fun todayCircle(geometry: TodayMonthGeometry): Int? = when {
        geometry.rowTextSizeDp > 12f && geometry.rowHeightDp >= 20f ->
            R.drawable.today_widget_circle_xlarge
        geometry.rowHeightDp >= 17f -> R.drawable.today_widget_circle_large
        geometry.rowHeightDp >= 14f -> R.drawable.today_widget_circle_medium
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
