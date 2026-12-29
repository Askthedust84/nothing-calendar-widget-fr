package com.adioquino.nothingcalendar.settings

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.adioquino.nothingcalendar.widget.presentation.localeFirstDayOfWeek
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val dataStore = context.applicationContext.settingsDataStore

    override val widgetSettings: Flow<WidgetSettings> = dataStore.data.map { it.toWidgetSettings() }

    override suspend fun update(transform: (WidgetSettings) -> WidgetSettings) {
        dataStore.edit { preferences ->
            val old = preferences.toWidgetSettings()
            val new = transform(old)
            val selection = new.selectedCalendarIds
            if (selection == null) {
                preferences.remove(SELECTED_CALENDAR_IDS)
            } else {
                preferences[SELECTED_CALENDAR_IDS] = selection.map(Long::toString).toSet()
            }
            // Only stored once chosen, so that until then it keeps following the system language.
            if (new.firstDayOfWeek != old.firstDayOfWeek) {
                preferences[FIRST_DAY_OF_WEEK] = new.firstDayOfWeek.name
            }
            preferences[SHOW_UPCOMING_DAYS] = new.showUpcomingDays
            preferences[LOOK_AHEAD_DAYS] = new.lookAheadDays
            preferences[SHOW_ALL_DAY_EVENTS] = new.showAllDayEvents
        }
    }

    private fun Preferences.toWidgetSettings() = WidgetSettings(
        selectedCalendarIds = this[SELECTED_CALENDAR_IDS]?.mapNotNull(String::toLongOrNull)?.toSet(),
        firstDayOfWeek = this[FIRST_DAY_OF_WEEK]
            ?.let { stored -> runCatching { DayOfWeek.valueOf(stored) }.getOrNull() }
            ?.takeIf { it == DayOfWeek.MONDAY || it == DayOfWeek.SUNDAY }
            ?: localeFirstDayOfWeek(),
        showUpcomingDays = this[SHOW_UPCOMING_DAYS] ?: true,
        lookAheadDays = this[LOOK_AHEAD_DAYS]?.takeIf { it in WidgetSettings.LOOK_AHEAD_OPTIONS }
            ?: WidgetSettings.DEFAULT_LOOK_AHEAD_DAYS,
        showAllDayEvents = this[SHOW_ALL_DAY_EVENTS] ?: true,
    )

    private companion object {
        val SELECTED_CALENDAR_IDS = stringSetPreferencesKey("selected_calendar_ids")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val SHOW_UPCOMING_DAYS = booleanPreferencesKey("show_upcoming_days")
        val LOOK_AHEAD_DAYS = intPreferencesKey("look_ahead_days")
        val SHOW_ALL_DAY_EVENTS = booleanPreferencesKey("show_all_day_events")
    }
}
