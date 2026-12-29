package com.adioquino.nothingcalendar

import android.app.Application
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import com.adioquino.nothingcalendar.widget.render.WidgetRefreshRequester
import com.google.android.material.color.DynamicColors

class NothingCalendarApplication : Application() {
    private val handler = Handler(Looper.getMainLooper())
    private val redrawWidgets = Runnable {
        WidgetRefreshRequester.refreshTodayAgenda(this, redrawOnly = true)
    }

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handler.removeCallbacks(redrawWidgets)
        handler.postDelayed(redrawWidgets, REDRAW_DELAY_MS)
    }

    private companion object {
        const val REDRAW_DELAY_MS = 1_500L
    }
}
