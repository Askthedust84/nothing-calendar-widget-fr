package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.adioquino.nothingcalendar.widget.today.TodayAgendaWidgetProvider

object WidgetRefreshRequester {
    fun refreshAll(context: Context) = refreshTodayAgenda(context)

    fun refreshTodayAgenda(context: Context, redrawOnly: Boolean = false) {
        refreshProviders(context, listOf(TodayAgendaWidgetProvider::class.java), redrawOnly)
    }

    private fun refreshProviders(
        context: Context,
        providers: List<Class<out android.appwidget.AppWidgetProvider>>,
        redrawOnly: Boolean,
    ) {
        val appContext = context.applicationContext
        val action = if (redrawOnly) {
            TodayAgendaWidgetProvider.ACTION_REDRAW
        } else {
            AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        providers.forEach { providerClass ->
            val component = ComponentName(appContext, providerClass)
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
