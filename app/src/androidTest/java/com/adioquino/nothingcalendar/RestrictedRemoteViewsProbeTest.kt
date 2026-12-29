package com.adioquino.nothingcalendar

import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestrictedRemoteViewsProbeTest {
    @Test
    fun inflateEveryWidgetLayoutWithRestrictedHostContext() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val target = instrumentation.targetContext
        val host = instrumentation.context
        listOf(
            R.layout.widget_today_agenda,
            R.layout.widget_today_agenda_heading,
            R.layout.widget_today_agenda_row,
            R.layout.widget_today_agenda_chips,
            R.layout.widget_today_month,
            R.layout.widget_today_month_event,
            R.layout.widget_today_month_week,
        ).forEach { layout ->
            RemoteViews(target.packageName, layout).apply(host, null)
        }
    }
}
