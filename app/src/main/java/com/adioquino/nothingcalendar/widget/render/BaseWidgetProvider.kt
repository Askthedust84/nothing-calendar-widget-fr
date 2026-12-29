package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

abstract class BaseWidgetProvider : AppWidgetProvider() {
    protected abstract val kind: WidgetKind

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REDRAW -> {
                val manager = AppWidgetManager.getInstance(context)
                WidgetUpdateCoordinator.redraw(
                    context, manager, allWidgetIds(context, manager), kind, goAsync(),
                )
            }
            in REFRESH_ACTIONS -> refresh(context, intent)
            else -> super.onReceive(context, intent)
        }
    }

    private fun refresh(context: Context, intent: Intent) {
        val manager = AppWidgetManager.getInstance(context)
        val requestedId = intent.getIntExtra(
            WidgetRefreshScheduler.EXTRA_APP_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        val ids = if (requestedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            intArrayOf(requestedId)
        } else {
            allWidgetIds(context, manager)
        }
        if (ids.isNotEmpty()) {
            WidgetUpdateCoordinator.update(context, manager, ids, kind, goAsync())
        }
    }

    private fun allWidgetIds(context: Context, manager: AppWidgetManager): IntArray =
        manager.getAppWidgetIds(ComponentName(context, javaClass))

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetUpdateCoordinator.update(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            kind = kind,
            pendingResult = goAsync(),
        )
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetRefreshScheduler.cancel(context, it, kind) }
        WidgetUpdateCoordinator.invalidate(appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetUpdateCoordinator.resize(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            kind = kind,
            pendingResult = goAsync(),
        )
    }

    companion object {
        const val ACTION_REDRAW = "com.adioquino.nothingcalendar.REDRAW"
        private val REFRESH_ACTIONS = setOf(
            WidgetRefreshScheduler.ACTION_REFRESH_BOUNDARY,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
        )
    }
}
