package com.adioquino.nothingcalendar.widget.render

import android.content.Context
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.today.TodayAgendaStatus

internal fun TodayAgendaStatus.message(context: Context): String = when (this) {
    TodayAgendaStatus.EMPTY -> context.getString(R.string.widget_today_agenda_empty)
    TodayAgendaStatus.LOADING -> context.getString(R.string.widget_loading_compact)
    TodayAgendaStatus.PERMISSION_DENIED -> {
        context.getString(R.string.widget_calendar_access_required)
    }
    TodayAgendaStatus.NO_CALENDARS -> context.getString(R.string.widget_no_calendars_available)
    TodayAgendaStatus.PROVIDER_FAILURE -> context.getString(R.string.widget_provider_failure)
    TodayAgendaStatus.EVENTS -> error("Event status does not have a message")
}
