package com.adioquino.nothingcalendar.widget.render

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.agenda.AgendaLineModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRenderModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.today.TodayAgendaGeometry
import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineSpacing
import com.adioquino.nothingcalendar.widget.today.TodayDateModel

class TodayAgendaRemoteViewsRenderer(
    private val context: Context,
    private val textMeasurer: WidgetTextMeasurer,
    private val eventIntent: (AgendaRowModel) -> PendingIntent,
) {
    private val resources = context.resources
    private val density = resources.displayMetrics.density
    private val colors = CalendarColorWriter(context)
    private val allDayRows = AllDayRowRenderer(context, textMeasurer)

    fun renderFrame(views: RemoteViews, date: TodayDateModel, geometry: TodayAgendaGeometry) {
        val padding = px(geometry.paddingDp)
        views.setViewPadding(R.id.widget_root, padding, 0, padding, 0)
        val dateSpacing = geometry.spacing(groupGaps = 0)
        views.setViewPadding(R.id.today_date_section, 0, px(dateSpacing.topDp), 0, 0)
        views.setTextViewText(R.id.today_weekday, date.weekday)
        views.setTextViewTextSize(
            R.id.today_weekday, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        setTextLineHeight(
            views, R.id.today_weekday, geometry.lineMetrics.titleLineHeightDp, dateSpacing,
        )
        val monthFits =
            textMeasurer.secondaryTextWidthPx(date.month) <= px(geometry.dateColumnWidthDp)
        views.setTextViewText(R.id.today_month, if (monthFits) date.month else date.shortMonth)
        views.setViewVisibility(
            R.id.today_month, if (geometry.showMonth) View.VISIBLE else View.GONE,
        )
        setTextLineHeight(
            views, R.id.today_month, geometry.lineMetrics.secondaryLineHeightDp, dateSpacing,
        )
        val dayInset = px(geometry.dayInsetDp)
        views.setViewPadding(R.id.today_day_image, 0, dayInset, 0, dayInset)
        views.setImageViewBitmap(
            R.id.today_day_image,
            DotMatrixDigits.render(
                context, date.day, geometry.dayHeightDp, geometry.dateColumnWidthDp,
            ),
        )
        views.setContentDescription(R.id.today_day_image, date.day)
    }

    fun renderEvents(views: RemoteViews, model: AgendaRenderModel, geometry: TodayAgendaGeometry) {
        views.setViewVisibility(R.id.agenda_message, View.GONE)
        views.setViewVisibility(R.id.agenda_lines, View.VISIBLE)
        views.removeAllViews(R.id.agenda_lines)
        val spacing = geometry.spacing(
            groupGaps = model.lines.drop(1).count { it is AgendaLineModel.Heading },
        )
        setListPadding(views, geometry, spacing)
        model.lines.forEachIndexed { index, line ->
            val lineViews = when (line) {
                is AgendaLineModel.Heading ->
                    heading(line.label, geometry, spacing, gapAbove = index > 0)
                is AgendaLineModel.AllDay -> chipLine(line.events, geometry, spacing)
                is AgendaLineModel.Event -> eventRow(line.event, geometry, spacing)
            }
            views.addView(R.id.agenda_lines, lineViews)
        }
        val hasOverflow = model.hiddenEventCount > 0
        views.setViewVisibility(R.id.agenda_overflow, if (hasOverflow) View.VISIBLE else View.GONE)
        if (hasOverflow) {
            views.setTextViewText(
                R.id.agenda_overflow,
                context.getString(R.string.widget_more_events, model.hiddenEventCount),
            )
            setTextLineHeight(
                views, R.id.agenda_overflow, geometry.lineMetrics.secondaryLineHeightDp, spacing,
            )
        }
    }

    fun renderMessage(views: RemoteViews, message: String, geometry: TodayAgendaGeometry) {
        views.removeAllViews(R.id.agenda_lines)
        views.setViewVisibility(R.id.agenda_lines, View.GONE)
        views.setViewVisibility(R.id.agenda_overflow, View.GONE)
        views.setViewVisibility(R.id.agenda_message, View.VISIBLE)
        views.setTextViewText(R.id.agenda_message, message)
        val spacing = geometry.spacing(groupGaps = 0)
        setListPadding(views, geometry, spacing)
        val top = (spacing.pitchDp - geometry.lineMetrics.titleLineHeightDp) / 2f
        views.setViewPadding(R.id.agenda_message, 0, px(top).coerceAtLeast(0), 0, 0)
    }

    private fun setListPadding(
        views: RemoteViews,
        geometry: TodayAgendaGeometry,
        spacing: TodayAgendaLineSpacing,
    ) {
        val gap = px(geometry.columnGapDp)
        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        views.setViewPadding(
            R.id.today_agenda_section,
            if (rtl) 0 else gap, px(spacing.topDp), if (rtl) gap else 0, 0,
        )
    }

    private fun heading(
        label: String,
        geometry: TodayAgendaGeometry,
        spacing: TodayAgendaLineSpacing,
        gapAbove: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_heading)
        views.setTextViewText(R.id.agenda_heading, label)
        views.setTextViewTextSize(
            R.id.agenda_heading, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        setTextLineHeight(
            views, R.id.agenda_heading, geometry.lineMetrics.titleLineHeightDp, spacing,
        )
        val gap = if (gapAbove) px(spacing.groupGapDp) else 0
        views.setViewPadding(R.id.agenda_line, 0, gap, 0, 0)
        return views
    }

    private fun eventRow(
        row: AgendaRowModel,
        geometry: TodayAgendaGeometry,
        spacing: TodayAgendaLineSpacing,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_row)
        views.setTextViewText(R.id.agenda_title, row.title)
        views.setTextViewTextSize(
            R.id.agenda_title, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        views.setTextViewText(R.id.agenda_time, row.timeLabel)
        views.setViewVisibility(R.id.agenda_time, if (row.isOngoing) View.GONE else View.VISIBLE)
        views.setViewVisibility(R.id.agenda_now, if (row.isOngoing) View.VISIBLE else View.GONE)
        colors.setBar(views, R.id.agenda_bar, row.calendarColor)
        val lineHeight = geometry.lineMetrics.titleLineHeightDp
        setLineHeight(views, spacing) {
            val vertical = px((spacing.pitchDp - lineHeight) / 2f)
            setViewPadding(R.id.agenda_line, 0, vertical, 0, vertical)
        }
        views.setOnClickPendingIntent(R.id.agenda_line, eventIntent(row))
        return views
    }

    private fun chipLine(
        events: List<AgendaRowModel>,
        geometry: TodayAgendaGeometry,
        spacing: TodayAgendaLineSpacing,
    ): RemoteViews {
        val views = allDayRows.create(
            events = events,
            textSizeSp = geometry.titleTextSizeSp,
            rowWidthPx = geometry.listWidthDp * density,
            eventIntent = eventIntent,
        )
        val gap = px(geometry.chipGapDp / 2f)
        views.setViewPadding(R.id.agenda_line, 0, gap, 0, gap)
        setLineHeight(views, spacing) {
            val vertical = px(
                (spacing.pitchDp - geometry.chipGapDp -
                    geometry.lineMetrics.titleLineHeightDp) / 2f,
            ).coerceAtLeast(0)
            allDayRows.setVerticalPadding(this, vertical)
        }
        return views
    }

    private fun setTextLineHeight(
        views: RemoteViews,
        viewId: Int,
        textHeightDp: Int,
        spacing: TodayAgendaLineSpacing,
    ) = setLineHeight(views, spacing, viewId) {
        val vertical = px((spacing.pitchDp - textHeightDp) / 2f).coerceAtLeast(0)
        setViewPadding(viewId, 0, vertical, 0, vertical)
    }

    /** Exact line height where Android allows it; [paddingFallback] gets close on older versions. */
    private inline fun setLineHeight(
        views: RemoteViews,
        spacing: TodayAgendaLineSpacing,
        viewId: Int = R.id.agenda_line,
        paddingFallback: RemoteViews.() -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewLayoutHeight(
                viewId, spacing.pitchDp, TypedValue.COMPLEX_UNIT_DIP,
            )
        } else {
            views.paddingFallback()
        }
    }

    private fun px(dp: Int): Int = px(dp.toFloat())

    private fun px(dp: Float): Int = Math.round(dp * density)
}
