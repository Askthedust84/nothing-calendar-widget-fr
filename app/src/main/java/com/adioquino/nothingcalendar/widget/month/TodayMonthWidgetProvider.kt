package com.adioquino.nothingcalendar.widget.month

import com.adioquino.nothingcalendar.widget.render.BaseWidgetProvider
import com.adioquino.nothingcalendar.widget.render.WidgetKind

class TodayMonthWidgetProvider : BaseWidgetProvider() {
    override val kind get() = WidgetKind.TODAY_MONTH
}
