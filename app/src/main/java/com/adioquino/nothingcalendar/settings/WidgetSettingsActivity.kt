package com.adioquino.nothingcalendar.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.calendar.data.CalendarDataModule
import com.adioquino.nothingcalendar.calendar.data.CalendarReadResult
import com.adioquino.nothingcalendar.calendar.domain.CalendarSelectionResolver
import com.adioquino.nothingcalendar.calendar.domain.DeviceCalendar
import com.adioquino.nothingcalendar.theme.TodayWidgetPalette
import com.adioquino.nothingcalendar.widget.render.WidgetRefreshRequester
import com.google.android.material.materialswitch.MaterialSwitch
import java.time.DayOfWeek
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WidgetSettingsActivity : AppCompatActivity() {
    private val repository by lazy { DataStoreSettingsRepository(applicationContext) }
    private var calendars: List<DeviceCalendar> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_settings)
        showEdgeToEdge(findViewById(R.id.screen))
        findViewById<View>(R.id.back).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        row(R.id.upcoming_days, R.string.upcoming_days, R.string.upcoming_days_detail)
        row(R.id.all_day_events, R.string.all_day_events, R.string.all_day_events_detail)
        LOOK_AHEAD_IDS.forEach { (id, days) ->
            findViewById<RadioButton>(id).text =
                resources.getQuantityString(R.plurals.look_ahead_days, days, days)
        }
        if (resources.configuration.fontScale > LARGE_FONT_SCALE) {
            listOf(R.id.look_ahead_row, R.id.week_start_row).forEach(::stackRow)
        }
        showAbout()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                showCalendars(CalendarDataModule.repository(applicationContext).calendars())
                repository.widgetSettings.collect(::showSettings)
            }
        }
    }

    private fun row(viewId: Int, titleRes: Int, detailRes: Int) =
        findViewById<TextView>(viewId).setRowText(getString(titleRes), getString(detailRes))

    /** Puts the choices below their label, where large text needs the width. */
    private fun stackRow(rowId: Int) {
        val row = findViewById<LinearLayout>(rowId)
        row.orientation = LinearLayout.VERTICAL
        row.children.first().layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        row.children.last().updateLayoutParams<LinearLayout.LayoutParams> {
            marginStart = 0
            topMargin = resources.getDimensionPixelSize(R.dimen.stacked_row_gap)
        }
    }

    private fun showCalendars(result: CalendarReadResult<List<DeviceCalendar>>) {
        calendars = (result as? CalendarReadResult.Success)?.value.orEmpty()
            .sortedWith(compareBy({ it.accountName.lowercase() }, { it.name.lowercase() }))
        val list = findViewById<LinearLayout>(R.id.calendar_list)
        list.removeAllViews()
        if (calendars.isEmpty()) {
            val message = layoutInflater.inflate(R.layout.settings_message, list, false) as TextView
            message.setText(
                when (result) {
                    is CalendarReadResult.Success -> R.string.calendars_none
                    CalendarReadResult.PermissionDenied -> R.string.calendars_need_access
                    is CalendarReadResult.Failure -> R.string.calendars_unavailable
                },
            )
            list.addView(message)
            return
        }
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = TodayWidgetPalette.load(this, night)
        calendars.forEach { calendar ->
            val row = layoutInflater.inflate(R.layout.settings_switch, list, false) as MaterialSwitch
            row.tag = calendar.id
            row.setRowText(calendar.name, calendar.accountName.takeIf { it != calendar.name })
            row.setCompoundDrawablesRelative(colorBar(palette.barColor(calendar.color)), null, null, null)
            list.addView(row)
        }
    }

    private fun colorBar(color: Int) = GradientDrawable().apply {
        val barWidth = resources.getDimensionPixelSize(R.dimen.today_widget_bar)
        setColor(color)
        cornerRadius = barWidth / 2f
        setBounds(0, 0, barWidth, resources.getDimensionPixelSize(R.dimen.settings_bar_height))
    }

    private fun showSettings(settings: WidgetSettings) {
        val selected = CalendarSelectionResolver.resolve(calendars, settings.selectedCalendarIds)
        findViewById<LinearLayout>(R.id.calendar_list).children
            .filterIsInstance<MaterialSwitch>()
            .forEach { row ->
                val id = row.tag as Long
                bind(row, id in selected) { checked ->
                    change {
                        it.copy(
                            selectedCalendarIds = CalendarSelectionResolver.withCalendar(
                                calendars, it.selectedCalendarIds, id, checked,
                            ),
                        )
                    }
                }
            }
        bind(findViewById(R.id.upcoming_days), settings.showUpcomingDays) { checked ->
            change { it.copy(showUpcomingDays = checked) }
        }
        bind(findViewById(R.id.all_day_events), settings.showAllDayEvents) { checked ->
            change { it.copy(showAllDayEvents = checked) }
        }
        val lookAhead = findViewById<RadioGroup>(R.id.look_ahead)
        bind(lookAhead, LOOK_AHEAD_IDS, settings.lookAheadDays) { days ->
            change { it.copy(lookAheadDays = days) }
        }
        lookAhead.children.forEach { it.isEnabled = settings.showUpcomingDays }
        findViewById<View>(R.id.look_ahead_row).alpha =
            if (settings.showUpcomingDays) 1f else DISABLED_ALPHA
        bind(findViewById(R.id.week_start), WEEK_START_IDS, settings.firstDayOfWeek) { day ->
            change { it.copy(firstDayOfWeek = day) }
        }
    }

    /** Shows a stored value without reporting it back as a change. */
    private fun bind(button: CompoundButton, checked: Boolean, onChange: (Boolean) -> Unit) {
        button.setOnCheckedChangeListener(null)
        button.isChecked = checked
        button.setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
    }

    private fun <T> bind(group: RadioGroup, options: Map<Int, T>, value: T, onChange: (T) -> Unit) {
        group.setOnCheckedChangeListener(null)
        group.check(options.entries.first { it.value == value }.key)
        group.setOnCheckedChangeListener { _, id -> options[id]?.let(onChange) }
    }

    private fun change(transform: (WidgetSettings) -> WidgetSettings) {
        lifecycleScope.launch {
            // Still saved when the user leaves right after a tap.
            withContext(NonCancellable) {
                repository.update(transform)
                WidgetRefreshRequester.refreshAll(applicationContext)
            }
        }
    }

    private fun showAbout() {
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        findViewById<TextView>(R.id.version).setRowText(getString(R.string.version), version)
        findViewById<TextView>(R.id.source_code).apply {
            setRowText(getString(R.string.source_code), getString(R.string.source_code_detail))
            setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, SOURCE_URL.toUri()))
                } catch (_: ActivityNotFoundException) {
                    // No browser on this phone.
                }
            }
        }
    }

    private companion object {
        const val SOURCE_URL = "https://github.com/thrddqno/nothing-calendar-widget"
        const val LARGE_FONT_SCALE = 1.3f
        const val DISABLED_ALPHA = 0.4f
        val LOOK_AHEAD_IDS = mapOf(
            R.id.look_ahead_7 to 7,
            R.id.look_ahead_14 to 14,
            R.id.look_ahead_30 to 30,
        )
        val WEEK_START_IDS = mapOf(
            R.id.week_start_sunday to DayOfWeek.SUNDAY,
            R.id.week_start_monday to DayOfWeek.MONDAY,
        )
    }
}
