package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import java.time.Instant

interface WidgetRenderingEngine {
    fun render(
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        state: WidgetLoadState,
    )

    fun createViews(size: WidgetSize, state: WidgetLoadState, now: Instant): RemoteViews

    companion object {
        fun create(context: Context, kind: WidgetKind): WidgetRenderingEngine = when (kind) {
            WidgetKind.TODAY_AGENDA -> TodayAgendaWidgetRenderingEngine(context)
            WidgetKind.TODAY_MONTH -> TodayMonthWidgetRenderingEngine(context)
        }
    }
}
