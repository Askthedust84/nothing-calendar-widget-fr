package com.adioquino.nothingcalendar.widget.render

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.agenda.AgendaRowModel
import com.adioquino.nothingcalendar.widget.today.AllDayChipWidthPolicy

/** One row with one or two all-day events, which always fill it. */
class AllDayRowRenderer(
    context: Context,
    private val textMeasurer: WidgetTextMeasurer,
) {
    private val packageName = context.packageName
    private val colors = CalendarColorWriter(context)
    private val inset = context.resources.getDimensionPixelSize(R.dimen.today_widget_chip_inset)
    private val barWidth = context.resources.getDimension(R.dimen.today_widget_bar)
    private val spacing = context.resources.getDimension(R.dimen.today_widget_chip_spacing)

    fun create(
        events: List<AgendaRowModel>,
        textSizeSp: Float,
        rowWidthPx: Float,
        eventIntent: (AgendaRowModel) -> PendingIntent,
    ): RemoteViews {
        val views = RemoteViews(packageName, R.layout.widget_today_agenda_chips)
        CHIP_IDS.forEachIndexed { index, chipId ->
            val event = events.getOrNull(index)
            views.setViewVisibility(chipId, if (event == null) View.GONE else View.VISIBLE)
            if (event == null) return@forEachIndexed
            views.setTextViewText(TITLE_IDS[index], event.title)
            views.setTextViewTextSize(TITLE_IDS[index], TypedValue.COMPLEX_UNIT_SP, textSizeSp)
            colors.setBar(views, BAR_IDS[index], event.calendarColor)
            colors.setChip(views, BACKGROUND_IDS[index], event.calendarColor)
            views.setOnClickPendingIntent(chipId, eventIntent(event))
        }
        if (events.size == 2 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val (first, second) = AllDayChipWidthPolicy.split(
                availableWidth = rowWidthPx - spacing,
                firstNatural = naturalWidthPx(events[0].title, textSizeSp),
                secondNatural = naturalWidthPx(events[1].title, textSizeSp),
            )
            views.setViewLayoutWidth(CHIP_IDS[0], first, TypedValue.COMPLEX_UNIT_PX)
            views.setViewLayoutWidth(CHIP_IDS[1], second, TypedValue.COMPLEX_UNIT_PX)
        }
        return views
    }

    fun setVerticalPadding(views: RemoteViews, paddingPx: Int) =
        CONTENT_IDS.forEach { views.setViewPadding(it, inset, paddingPx, inset, paddingPx) }

    /** Whether both titles fit on one row without being cut off. */
    fun fits(first: String, second: String, textSizeSp: Float, rowWidthPx: Float): Boolean {
        val firstWidth = naturalWidthPx(first, textSizeSp)
        val secondWidth = naturalWidthPx(second, textSizeSp)
        // Older versions cannot set a width, so both get half of the row.
        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            firstWidth + secondWidth
        } else {
            maxOf(firstWidth, secondWidth) * 2
        }
        return needed + spacing <= rowWidthPx
    }

    private fun naturalWidthPx(title: String, textSizeSp: Float): Float =
        textMeasurer.textWidthPx(title, textSizeSp) + inset * 2 + barWidth

    private companion object {
        val CHIP_IDS = intArrayOf(R.id.all_day_chip_0, R.id.all_day_chip_1)
        val BACKGROUND_IDS = intArrayOf(R.id.all_day_background_0, R.id.all_day_background_1)
        val CONTENT_IDS = intArrayOf(R.id.all_day_content_0, R.id.all_day_content_1)
        val BAR_IDS = intArrayOf(R.id.all_day_bar_0, R.id.all_day_bar_1)
        val TITLE_IDS = intArrayOf(R.id.all_day_title_0, R.id.all_day_title_1)
    }
}
