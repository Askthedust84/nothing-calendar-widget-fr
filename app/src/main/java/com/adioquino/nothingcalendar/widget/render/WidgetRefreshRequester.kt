package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetRefreshRequester {
    fun refreshAll(context: Context, redrawOnly: Boolean = false) {
        val appContext = context.applicationContext
        val action = if (redrawOnly) {
            BaseWidgetProvider.ACTION_REDRAW
        } else {
            AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        WidgetKind.entries.forEach { kind ->
            val component = ComponentName(appContext, kind.provider)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
            if (appWidgetIds.isNotEmpty()) {
                appContext.sendBroadcast(
                    Intent(action).apply {
                        this.component = component
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                    },
                )
            }
        }
    }
}
