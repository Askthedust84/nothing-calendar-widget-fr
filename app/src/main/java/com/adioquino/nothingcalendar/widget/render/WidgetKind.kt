package com.adioquino.nothingcalendar.widget.render

import com.adioquino.nothingcalendar.widget.month.TodayMonthWidgetProvider
import com.adioquino.nothingcalendar.widget.today.TodayAgendaWidgetProvider

enum class WidgetKind(val provider: Class<out BaseWidgetProvider>) {
    TODAY_AGENDA(TodayAgendaWidgetProvider::class.java),
    TODAY_MONTH(TodayMonthWidgetProvider::class.java),
}
