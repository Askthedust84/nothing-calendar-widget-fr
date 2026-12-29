package com.adioquino.nothingcalendar.widget.presentation

import com.adioquino.nothingcalendar.calendar.data.CalendarPermissionChecker
import com.adioquino.nothingcalendar.calendar.data.CalendarReadFailure
import com.adioquino.nothingcalendar.calendar.data.CalendarReadResult
import com.adioquino.nothingcalendar.calendar.data.CalendarRepository
import com.adioquino.nothingcalendar.calendar.domain.CalendarEventProcessor
import com.adioquino.nothingcalendar.calendar.domain.CalendarQueryRange
import com.adioquino.nothingcalendar.calendar.domain.CalendarSelectionResolver
import com.adioquino.nothingcalendar.settings.SettingsRepository
import com.adioquino.nothingcalendar.settings.WidgetSettings
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class WidgetDataLoader(
    private val calendarRepository: CalendarRepository,
    private val settingsRepository: SettingsRepository,
    private val permissionChecker: CalendarPermissionChecker,
    private val clock: Clock = Clock.systemUTC(),
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun load(): WidgetLoadState = withContext(ioDispatcher) {
        val now = clock.instant()
        val fallbackSnapshot = WidgetSnapshotFactory.empty(now, zoneId, localeFirstDayOfWeek())
        val hasPermission = permissionChecker.canReadCalendar()

        try {
            val settings = settingsRepository.widgetSettings.first()
            val emptySnapshot = WidgetSnapshotFactory.empty(now, zoneId, settings.firstDayOfWeek)
            if (!hasPermission) return@withContext WidgetLoadState.PermissionDenied(emptySnapshot)
            loadSnapshot(now, settings, emptySnapshot)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            if (!hasPermission) return@withContext WidgetLoadState.PermissionDenied(fallbackSnapshot)
            WidgetLoadState.ProviderFailure(
                CalendarReadFailure.PROVIDER_UNAVAILABLE,
                fallbackSnapshot,
            )
        }
    }

    private suspend fun loadSnapshot(
        now: Instant,
        settings: WidgetSettings,
        emptySnapshot: WidgetSnapshot,
    ): WidgetLoadState {
        val calendars = when (val result = calendarRepository.calendars()) {
            is CalendarReadResult.Success -> result.value
            CalendarReadResult.PermissionDenied -> return WidgetLoadState.PermissionDenied(emptySnapshot)
            is CalendarReadResult.Failure -> {
                return WidgetLoadState.ProviderFailure(result.reason, emptySnapshot)
            }
        }
        val selectedIds = CalendarSelectionResolver.resolve(calendars, settings.selectedCalendarIds)
        if (selectedIds.isEmpty()) return WidgetLoadState.NoAvailableCalendars(emptySnapshot)

        val today = now.atZone(zoneId).toLocalDate()
        val month = YearMonth.from(today)
        val visibleRange = WidgetSnapshotFactory.visibleDateRange(month, settings.firstDayOfWeek)
        val lookAheadEnd = now.plus(Duration.ofDays(settings.lookAheadDays.toLong()))
        val eventRange = CalendarQueryRange(
            visibleRange.start.atStartOfDay(zoneId).toInstant(),
            maxOf(
                visibleRange.endExclusive.atStartOfDay(zoneId).toInstant(),
                lookAheadEnd,
            ),
        )
        val events = when (val result = calendarRepository.events(eventRange, selectedIds)) {
            is CalendarReadResult.Success -> result.value
            CalendarReadResult.PermissionDenied -> return WidgetLoadState.PermissionDenied(emptySnapshot)
            is CalendarReadResult.Failure -> {
                return WidgetLoadState.ProviderFailure(result.reason, emptySnapshot)
            }
        }
        val agendaEvents = CalendarEventProcessor.chronological(events).filter { event ->
            // All-day events are stored as whole UTC days.
            val dayZone = if (event.isAllDay) ZoneOffset.UTC else zoneId
            val start = if (event.isAllDay) today.atStartOfDay(dayZone).toInstant() else now
            val end = if (settings.showUpcomingDays) {
                lookAheadEnd
            } else {
                today.plusDays(1).atStartOfDay(dayZone).toInstant()
            }
            (settings.showAllDayEvents || !event.isAllDay) &&
                event.endsAt.isAfter(start) && event.startsAt.isBefore(end)
        }
        val indicators = CalendarEventProcessor.dateIndicators(
            events = events,
            firstDate = visibleRange.start,
            endDateExclusive = visibleRange.endExclusive,
            zoneId = zoneId,
        )
        val snapshot = WidgetSnapshotFactory.create(
            month = month,
            today = today,
            firstDayOfWeek = settings.firstDayOfWeek,
            indicators = indicators,
            agendaEvents = agendaEvents,
            now = now,
            lookAheadDays = settings.lookAheadDays.takeIf { settings.showUpcomingDays },
        )
        return if (agendaEvents.isEmpty()) {
            WidgetLoadState.NoUpcomingEvents(snapshot)
        } else {
            WidgetLoadState.Ready(snapshot)
        }
    }
}
