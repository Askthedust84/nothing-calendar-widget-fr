package com.adioquino.nothingcalendar.widget.render

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.today.TodayAgendaRefreshPolicy
import java.time.Instant
import java.time.ZoneId

object WidgetRefreshScheduler {
    const val ACTION_REFRESH_BOUNDARY =
        "com.adioquino.nothingcalendar.action.REFRESH_TODAY_AGENDA_BOUNDARY"
    const val EXTRA_APP_WIDGET_ID = "app_widget_id"

    fun schedule(
        context: Context,
        appWidgetId: Int,
        kind: WidgetKind,
        state: WidgetLoadState,
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        val occurrences = when (state) {
            is WidgetLoadState.Ready -> state.snapshot.agenda.occurrences
            is WidgetLoadState.NoUpcomingEvents -> state.snapshot.agenda.occurrences
            else -> emptyList()
        }
        val refreshAt = TodayAgendaRefreshPolicy.nextRefreshAt(occurrences, now, zoneId)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            refreshAt.toEpochMilli(),
            pendingIntent(context, appWidgetId, kind),
        )
    }

    fun cancel(context: Context, appWidgetId: Int, kind: WidgetKind) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(pendingIntent(context, appWidgetId, kind))
    }

    private fun pendingIntent(context: Context, appWidgetId: Int, kind: WidgetKind): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            appWidgetId,
            Intent(context, kind.provider).apply {
                action = ACTION_REFRESH_BOUNDARY
                putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
