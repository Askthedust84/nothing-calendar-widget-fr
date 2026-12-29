package com.adioquino.nothingcalendar.widget.today

import com.adioquino.nothingcalendar.widget.render.BaseWidgetProvider
import com.adioquino.nothingcalendar.widget.render.WidgetKind

class TodayAgendaWidgetProvider : BaseWidgetProvider() {
    override val kind get() = WidgetKind.TODAY_AGENDA
}
