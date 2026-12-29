package com.adioquino.nothingcalendar.settings

import java.time.DayOfWeek
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(
    settings: WidgetSettings = WidgetSettings(null, DayOfWeek.MONDAY),
) : SettingsRepository {
    override val widgetSettings = MutableStateFlow(settings)

    override suspend fun update(transform: (WidgetSettings) -> WidgetSettings) {
        widgetSettings.update(transform)
    }
}
