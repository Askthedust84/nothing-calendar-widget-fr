package com.adioquino.nothingcalendar.widget.render

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.theme.TodayWidgetPalette

/** Tints images with a calendar's colour, in light and dark versions where Android allows it. */
class CalendarColorWriter(private val context: Context) {
    private val lightPalette = TodayWidgetPalette.load(context, night = false)
    private val darkPalette = TodayWidgetPalette.load(context, night = true)

    fun setBar(views: RemoteViews, viewId: Int, calendarColor: Int?) =
        setImageColor(views, viewId) { it.barColor(calendarColor) }

    fun setChip(views: RemoteViews, viewId: Int, calendarColor: Int?) =
        setImageColor(views, viewId) { it.chipColor(calendarColor) }

    private inline fun setImageColor(
        views: RemoteViews,
        viewId: Int,
        color: (TodayWidgetPalette) -> Int,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorInt(viewId, "setColorFilter", color(lightPalette), color(darkPalette))
        } else {
            val uiMode = context.resources.configuration.uiMode
            val night = uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
            views.setInt(viewId, "setColorFilter", color(if (night) darkPalette else lightPalette))
        }
    }
}
