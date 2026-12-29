package com.adioquino.nothingcalendar.widget.render

import android.content.Context
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.agenda.AgendaEventFormatter
import com.adioquino.nothingcalendar.widget.agenda.AgendaFormatStrings
import java.time.ZoneId
import java.util.Locale

fun createTodayAgendaEventFormatter(context: Context): AgendaEventFormatter = AgendaEventFormatter(
    locale = Locale.getDefault(),
    zoneId = ZoneId.systemDefault(),
    use24HourTime = android.text.format.DateFormat.is24HourFormat(context),
    strings = AgendaFormatStrings(
        allDay = context.getString(R.string.widget_all_day),
        now = context.getString(R.string.widget_now),
        untitledEvent = context.getString(R.string.widget_untitled_event),
    ),
)
