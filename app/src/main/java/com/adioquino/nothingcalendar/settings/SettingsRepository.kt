package com.adioquino.nothingcalendar.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val widgetSettings: Flow<WidgetSettings>

    suspend fun update(transform: (WidgetSettings) -> WidgetSettings)
}
