package com.adioquino.nothingcalendar.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.presentation.WidgetDataModule
import com.adioquino.nothingcalendar.widget.render.DotMatrixDigits
import com.adioquino.nothingcalendar.widget.render.WidgetKind
import com.adioquino.nothingcalendar.widget.render.WidgetRefreshRequester
import com.adioquino.nothingcalendar.widget.today.TodayDatePresenter
import com.google.android.material.button.MaterialButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The home screen. Launchers store this class name in their shortcuts, so don't rename it. */
class SettingsActivity : AppCompatActivity() {
    private lateinit var accessCard: View
    private lateinit var accessButton: MaterialButton
    private var previewJob: Job? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // onResume follows and updates the screen.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        showEdgeToEdge(findViewById(R.id.screen))

        accessCard = findViewById(R.id.access_card)
        accessButton = findViewById(R.id.access_button)
        accessButton.setOnClickListener { handlePermissionAction() }

        val canPin = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported
        findViewById<View>(R.id.add_widget_hint).isVisible = !canPin
        WIDGETS.forEach { widget ->
            val card = findViewById<View>(widget.cardId)
            card.findViewById<TextView>(R.id.widget_title)
                .setRowText(getString(widget.titleRes), getString(R.string.widget_size))
            card.findViewById<View>(R.id.add_button).apply {
                isVisible = canPin
                contentDescription = getString(R.string.add_widget_named, getString(widget.titleRes))
                setOnClickListener { pinWidget(widget.kind) }
            }
        }
        findViewById<TextView>(R.id.open_widget_settings).apply {
            setRowText(getString(R.string.widget_settings), getString(R.string.widget_settings_detail))
            setOnClickListener {
                startActivity(Intent(context, WidgetSettingsActivity::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetRefreshRequester.refreshAll(applicationContext, redrawOnly = true)
        showDate()
        updatePermissionUi()
        showPreviews()
    }

    private fun showDate() {
        val date = TodayDatePresenter(Locale.getDefault(), ZoneId.systemDefault()).present(Instant.now())
        findViewById<ImageView>(R.id.date_day)
            .setImageBitmap(DotMatrixDigits.render(this, date.day, DAY_HEIGHT_DP, minWidthDp = 0))
        findViewById<TextView>(R.id.date_weekday).text = date.weekday
        findViewById<TextView>(R.id.date_month).text = date.month
        findViewById<View>(R.id.date_header).contentDescription =
            LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
    }

    private fun showPreviews() {
        previewJob?.cancel()
        previewJob = lifecycleScope.launch {
            val now = Instant.now()
            val state = if (hasCalendarPermission()) {
                WidgetDataModule.loader(applicationContext).load()
            } else {
                SampleEvents.state(this@SettingsActivity, now)
            }
            WIDGETS.forEach { widget ->
                findViewById<View>(widget.cardId)
                    .findViewById<WidgetPreviewFrame>(R.id.widget_preview)
                    .show(widget.kind, state, now)
            }
        }
    }

    private fun pinWidget(kind: WidgetKind) {
        AppWidgetManager.getInstance(this)
            .requestPinAppWidget(ComponentName(this, kind.provider), null, null)
    }

    private fun handlePermissionAction() {
        if (hasCalendarPermission()) return

        if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        } else if (getPreferences(MODE_PRIVATE).getBoolean(PERMISSION_REQUESTED, false)) {
            openAppSettings()
        } else {
            getPreferences(MODE_PRIVATE).edit {
                putBoolean(PERMISSION_REQUESTED, true)
            }
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    private fun updatePermissionUi() {
        val granted = hasCalendarPermission()
        refreshWidgetsIfPermissionChanged(granted)
        accessCard.isVisible = !granted
        if (!granted) {
            val requested = getPreferences(MODE_PRIVATE).getBoolean(PERMISSION_REQUESTED, false)
            accessButton.setText(
                if (requested && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
                    R.string.open_app_settings
                } else {
                    R.string.allow_calendar_access
                },
            )
        }
    }

    private fun refreshWidgetsIfPermissionChanged(granted: Boolean) {
        val preferences = getPreferences(MODE_PRIVATE)
        val hadPreviousState = preferences.contains(LAST_PERMISSION_GRANTED)
        val permissionChanged = hadPreviousState &&
            preferences.getBoolean(LAST_PERMISSION_GRANTED, false) != granted
        preferences.edit { putBoolean(LAST_PERMISSION_GRANTED, granted) }
        if (permissionChanged) WidgetRefreshRequester.refreshAll(applicationContext)
    }

    private fun hasCalendarPermission(): Boolean = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.READ_CALENDAR,
    ) == PackageManager.PERMISSION_GRANTED

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ),
        )
    }

    private class WidgetCard(val kind: WidgetKind, val cardId: Int, val titleRes: Int)

    private companion object {
        const val DAY_HEIGHT_DP = 46f
        val WIDGETS = listOf(
            WidgetCard(WidgetKind.TODAY_AGENDA, R.id.today_upcoming_card, R.string.today_upcoming),
            WidgetCard(WidgetKind.TODAY_MONTH, R.id.today_month_card, R.string.today_month),
        )
        const val PERMISSION_REQUESTED = "calendar_permission_requested"
        const val LAST_PERMISSION_GRANTED = "last_permission_granted"
    }
}
