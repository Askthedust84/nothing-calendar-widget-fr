package com.adioquino.nothingcalendar.widget.render

import android.app.PendingIntent
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.theme.TodayWidgetPalette
import com.adioquino.nothingcalendar.widget.agenda.AgendaLineModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRenderModel
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.today.AllDayChipWidthPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaGeometry
import com.adioquino.nothingcalendar.widget.today.TodayDateModel

class TodayAgendaRemoteViewsRenderer(
    private val context: Context,
    private val textMeasurer: WidgetTextMeasurer,
    private val eventIntent: (AgendaRowModel) -> PendingIntent,
) {
    private val resources = context.resources
    private val density = resources.displayMetrics.density
    private val lightPalette = TodayWidgetPalette.load(context, night = false)
    private val darkPalette = TodayWidgetPalette.load(context, night = true)

    fun renderFrame(views: RemoteViews, date: TodayDateModel, geometry: TodayAgendaGeometry) {
        val padding = px(geometry.paddingDp)
        views.setViewPadding(R.id.widget_root, padding, 0, padding, 0)
        val linesTop = px(geometry.linesTopDp)
        views.setViewPadding(R.id.today_date_section, 0, linesTop, 0, 0)
        val gap = px(geometry.columnGapDp)
        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        views.setViewPadding(
            R.id.today_agenda_section, if (rtl) 0 else gap, linesTop, if (rtl) gap else 0, 0,
        )
        views.setTextViewText(R.id.today_weekday, date.weekday)
        views.setTextViewTextSize(
            R.id.today_weekday, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        setTextLineHeight(
            views, R.id.today_weekday, geometry.lineMetrics.titleLineHeightDp, geometry,
        )
        val monthFits =
            textMeasurer.secondaryTextWidthPx(date.month) <= px(geometry.dateColumnWidthDp)
        views.setTextViewText(R.id.today_month, if (monthFits) date.month else date.shortMonth)
        views.setViewVisibility(
            R.id.today_month, if (geometry.showMonth) View.VISIBLE else View.GONE,
        )
        setTextLineHeight(
            views, R.id.today_month, geometry.lineMetrics.secondaryLineHeightDp, geometry,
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
        model.lines.forEach { line ->
            val lineViews = when (line) {
                is AgendaLineModel.Heading -> heading(line.label, geometry)
                is AgendaLineModel.AllDay -> chipLine(line.events, geometry)
                is AgendaLineModel.Event -> eventRow(line.event, geometry)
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
                views, R.id.agenda_overflow, geometry.lineMetrics.secondaryLineHeightDp, geometry,
            )
        }
    }

    fun renderMessage(views: RemoteViews, message: String, geometry: TodayAgendaGeometry) {
        views.removeAllViews(R.id.agenda_lines)
        views.setViewVisibility(R.id.agenda_lines, View.GONE)
        views.setViewVisibility(R.id.agenda_overflow, View.GONE)
        views.setViewVisibility(R.id.agenda_message, View.VISIBLE)
        views.setTextViewText(R.id.agenda_message, message)
        val top = (geometry.linePitchDp - geometry.lineMetrics.titleLineHeightDp) / 2f
        views.setViewPadding(R.id.agenda_message, 0, px(top).coerceAtLeast(0), 0, 0)
    }

    private fun heading(label: String, geometry: TodayAgendaGeometry): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_heading)
        views.setTextViewText(R.id.agenda_heading, label)
        setTextLineHeight(
            views, R.id.agenda_heading, geometry.lineMetrics.secondaryLineHeightDp, geometry,
        )
        return views
    }

    private fun eventRow(row: AgendaRowModel, geometry: TodayAgendaGeometry): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_row)
        views.setTextViewText(R.id.agenda_title, row.title)
        views.setTextViewTextSize(
            R.id.agenda_title, TypedValue.COMPLEX_UNIT_SP, geometry.titleTextSizeSp,
        )
        views.setTextViewText(R.id.agenda_time, row.timeLabel)
        views.setViewVisibility(R.id.agenda_time, if (row.isOngoing) View.GONE else View.VISIBLE)
        views.setViewVisibility(R.id.agenda_now, if (row.isOngoing) View.VISIBLE else View.GONE)
        setImageColor(views, R.id.agenda_dot) { it.dotColor(row.calendarColor) }
        val lineHeight = geometry.lineMetrics.titleLineHeightDp
        val inset = resources.getDimensionPixelSize(R.dimen.today_widget_chip_inset)
        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        setLineHeight(views, geometry) {
            val vertical = px((geometry.linePitchDp - lineHeight) / 2f)
            setViewPadding(
                R.id.agenda_line, if (rtl) 0 else inset, vertical, if (rtl) inset else 0, vertical,
            )
        }
        views.setOnClickPendingIntent(R.id.agenda_line, eventIntent(row))
        return views
    }

    private fun chipLine(events: List<AgendaRowModel>, geometry: TodayAgendaGeometry): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today_agenda_chips)
        val gap = px(geometry.chipGapDp / 2f)
        views.setViewPadding(R.id.agenda_line, 0, gap, 0, gap)
        CHIP_IDS.forEachIndexed { index, chipId ->
            val event = events.getOrNull(index)
            views.setViewVisibility(chipId, if (event == null) View.GONE else View.VISIBLE)
            if (event == null) return@forEachIndexed
            views.setTextViewText(CHIP_TITLE_IDS[index], event.title)
            setImageColor(views, CHIP_DOT_IDS[index]) { it.dotColor(event.calendarColor) }
            setImageColor(views, CHIP_BACKGROUND_IDS[index]) { it.chipColor(event.calendarColor) }
            views.setOnClickPendingIntent(chipId, eventIntent(event))
        }
        setLineHeight(views, geometry) {
            val inset = resources.getDimensionPixelSize(R.dimen.today_widget_chip_inset)
            val vertical = px(
                (geometry.linePitchDp - geometry.chipGapDp -
                    geometry.lineMetrics.secondaryLineHeightDp) / 2f,
            ).coerceAtLeast(0)
            CHIP_CONTENT_IDS.forEach { setViewPadding(it, inset, vertical, inset, vertical) }
        }
        if (events.size == 2 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val spacing = resources.getDimension(R.dimen.today_widget_chip_spacing)
            val (first, second) = AllDayChipWidthPolicy.split(
                availableWidth = geometry.listWidthDp * density - spacing,
                firstNatural = chipNaturalWidthPx(events[0].title),
                secondNatural = chipNaturalWidthPx(events[1].title),
            )
            views.setViewLayoutWidth(CHIP_IDS[0], first, TypedValue.COMPLEX_UNIT_PX)
            views.setViewLayoutWidth(CHIP_IDS[1], second, TypedValue.COMPLEX_UNIT_PX)
        }
        return views
    }

    private fun chipNaturalWidthPx(title: String): Float =
        textMeasurer.secondaryTextWidthPx(title) +
            resources.getDimension(R.dimen.today_widget_chip_inset) * 2 +
            resources.getDimension(R.dimen.today_widget_dot) +
            resources.getDimension(R.dimen.today_widget_dot_gap)

    private fun setTextLineHeight(
        views: RemoteViews,
        viewId: Int,
        textHeightDp: Int,
        geometry: TodayAgendaGeometry,
    ) = setLineHeight(views, geometry, viewId) {
        val vertical = px((geometry.linePitchDp - textHeightDp) / 2f).coerceAtLeast(0)
        setViewPadding(viewId, 0, vertical, 0, vertical)
    }

    /** Exact line height where Android allows it; [paddingFallback] gets close on older versions. */
    private inline fun setLineHeight(
        views: RemoteViews,
        geometry: TodayAgendaGeometry,
        viewId: Int = R.id.agenda_line,
        paddingFallback: RemoteViews.() -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewLayoutHeight(
                viewId, geometry.linePitchDp, TypedValue.COMPLEX_UNIT_DIP,
            )
        } else {
            views.paddingFallback()
        }
    }

    private inline fun setImageColor(
        views: RemoteViews,
        viewId: Int,
        color: (TodayWidgetPalette) -> Int,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorInt(viewId, "setColorFilter", color(lightPalette), color(darkPalette))
        } else {
            val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
            views.setInt(viewId, "setColorFilter", color(if (night) darkPalette else lightPalette))
        }
    }

    private fun px(dp: Int): Int = px(dp.toFloat())

    private fun px(dp: Float): Int = Math.round(dp * density)

    private companion object {
        val CHIP_IDS = intArrayOf(R.id.all_day_chip_0, R.id.all_day_chip_1)
        val CHIP_BACKGROUND_IDS = intArrayOf(R.id.all_day_background_0, R.id.all_day_background_1)
        val CHIP_CONTENT_IDS = intArrayOf(R.id.all_day_content_0, R.id.all_day_content_1)
        val CHIP_DOT_IDS = intArrayOf(R.id.all_day_dot_0, R.id.all_day_dot_1)
        val CHIP_TITLE_IDS = intArrayOf(R.id.all_day_title_0, R.id.all_day_title_1)
    }
}
