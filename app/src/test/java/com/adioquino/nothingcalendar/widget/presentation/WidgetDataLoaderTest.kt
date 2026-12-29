package com.adioquino.nothingcalendar.widget.presentation

import com.adioquino.nothingcalendar.calendar.data.CalendarPermissionChecker
import com.adioquino.nothingcalendar.calendar.data.CalendarReadFailure
import com.adioquino.nothingcalendar.calendar.data.CalendarReadResult
import com.adioquino.nothingcalendar.calendar.data.CalendarRepository
import com.adioquino.nothingcalendar.calendar.domain.CalendarEvent
import com.adioquino.nothingcalendar.calendar.domain.CalendarQueryRange
import com.adioquino.nothingcalendar.calendar.domain.DeviceCalendar
import com.adioquino.nothingcalendar.calendar.domain.MonthIndicators
import com.adioquino.nothingcalendar.settings.FakeSettingsRepository
import com.adioquino.nothingcalendar.settings.SettingsRepository
import com.adioquino.nothingcalendar.settings.WidgetSettings
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDataLoaderTest {
    private val now = Instant.parse("2026-05-10T12:00:00Z")
    private val calendar = DeviceCalendar(
        id = 1,
        name = "Calendar",
        accountName = "account@example.test",
        accountType = "test",
        color = 100,
        isVisible = true,
        syncEvents = true,
    )

    @Test
    fun `permission denial avoids repository queries`() = runBlocking {
        val repository = FakeCalendarRepository()
        val loader = loader(repository, permissionGranted = false)

        val state = loader.load() as WidgetLoadState.PermissionDenied
        assertTrue(state.snapshot.month.cells.all { it.indicators.count == 0 })
        assertTrue(state.snapshot.month.cells.any(WidgetMonthCell::isToday))
        assertEquals(0, repository.calendarCalls)
    }

    @Test
    fun `empty calendars produce no available calendars`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(emptyList()),
        )

        val state = loader(repository).load() as WidgetLoadState.NoAvailableCalendars
        assertTrue(state.snapshot.month.cells.all { it.indicators.count == 0 })
        assertEquals(0, repository.eventCalls)
    }

    @Test
    fun `removed selected calendar produces no available calendars`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
        )
        val settings = FakeSettingsRepository(
            WidgetSettings(setOf(99L), DayOfWeek.MONDAY),
        )

        assertTrue(
            loader(repository, settingsRepository = settings).load() is
                WidgetLoadState.NoAvailableCalendars,
        )
    }

    @Test
    fun `provider failure remains distinguishable from empty data`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Failure(CalendarReadFailure.PROVIDER_UNAVAILABLE),
        )

        val result = loader(repository).load() as WidgetLoadState.ProviderFailure
        assertEquals(CalendarReadFailure.PROVIDER_UNAVAILABLE, result.reason)
        assertTrue(result.snapshot.month.cells.all { it.indicators.count == 0 })
    }

    @Test
    fun `empty agenda returns snapshot with no upcoming state`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
        )

        val result = loader(repository).load() as WidgetLoadState.NoUpcomingEvents

        assertEquals(YearMonth.of(2026, 5), result.snapshot.month.displayedMonth)
        assertEquals(0, result.snapshot.agenda.totalEligibleEvents)
        assertEquals(35, result.snapshot.month.cells.size)
    }

    @Test
    fun `ready snapshot carries real occurrence and month indicator`() = runBlocking {
        val event = event("2026-05-10T11:00:00Z", "2026-05-10T13:00:00Z")
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            eventsResult = CalendarReadResult.Success(listOf(event)),
        )

        val result = loader(repository).load() as WidgetLoadState.Ready

        assertEquals(event.instanceId, result.snapshot.agenda.occurrences.single().occurrenceId)
        assertTrue(result.snapshot.agenda.occurrences.single().isOngoing)
        assertEquals(
            1,
            result.snapshot.month.cells.single { it.date.toString() == "2026-05-10" }.indicators.count,
        )
        assertEquals(1, repository.calendarCalls)
        assertEquals(1, repository.eventCalls)
        assertTrue(!repository.eventRanges.single().startsAt.isAfter(now))
        assertTrue(!repository.eventRanges.single().endsAt.isBefore(now.plus(Duration.ofDays(14))))
        assertEquals(listOf(setOf(1L)), repository.queriedCalendarIds)
    }

    @Test
    fun `successive refreshes reflect created modified and deleted events`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
        )
        val loader = loader(repository)

        assertTrue(loader.load() is WidgetLoadState.NoUpcomingEvents)

        repository.eventsResult = CalendarReadResult.Success(
            listOf(event("2026-05-10T13:00:00Z", "2026-05-10T14:00:00Z", "Created")),
        )
        val created = loader.load() as WidgetLoadState.Ready
        assertEquals("Created", created.snapshot.agenda.occurrences.single().title)

        repository.eventsResult = CalendarReadResult.Success(
            listOf(event("2026-05-10T13:00:00Z", "2026-05-10T14:00:00Z", "Modified")),
        )
        val modified = loader.load() as WidgetLoadState.Ready
        assertEquals("Modified", modified.snapshot.agenda.occurrences.single().title)

        repository.eventsResult = CalendarReadResult.Success(emptyList())
        assertTrue(loader.load() is WidgetLoadState.NoUpcomingEvents)
    }

    @Test
    fun `provider failure recovers on later refresh`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Failure(CalendarReadFailure.PROVIDER_UNAVAILABLE),
        )
        val loader = loader(repository)

        assertTrue(loader.load() is WidgetLoadState.ProviderFailure)

        repository.calendarsResult = CalendarReadResult.Success(listOf(calendar))
        repository.eventsResult = CalendarReadResult.Success(
            listOf(event("2026-05-10T13:00:00Z", "2026-05-10T14:00:00Z")),
        )

        assertTrue(loader.load() is WidgetLoadState.Ready)
    }

    @Test
    fun `later refresh removes completed event and admits event entering window`() = runBlocking {
        val endingSoon = event(
            "2026-05-10T11:00:00Z",
            "2026-05-10T13:00:00Z",
            "Ending soon",
        )
        val enteringLater = event(
            "2026-05-24T13:00:00Z",
            "2026-05-24T14:00:00Z",
            "Entering later",
        )
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            eventsResult = CalendarReadResult.Success(listOf(enteringLater, endingSoon)),
        )

        val initial = loader(repository).load() as WidgetLoadState.Ready
        assertEquals(listOf("Ending soon"), initial.snapshot.agenda.occurrences.map { it.title })

        val later = loader(
            repository,
            clock = Clock.fixed(now.plus(Duration.ofHours(2)), ZoneOffset.UTC),
        ).load() as WidgetLoadState.Ready
        assertEquals(listOf("Entering later"), later.snapshot.agenda.occurrences.map { it.title })
    }

    @Test
    fun `calendar visibility and selection changes apply on next refresh`() = runBlocking {
        val second = calendar.copy(id = 2, name = "Second")
        val hidden = calendar.copy(id = 3, name = "Hidden", isVisible = false)
        val settings = FakeSettingsRepository(
            WidgetSettings(setOf(2L), DayOfWeek.MONDAY),
        )
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar, second, hidden)),
        )
        val loader = loader(repository, settingsRepository = settings)

        loader.load()
        assertEquals(setOf(2L), repository.queriedCalendarIds.last())

        settings.update { it.copy(selectedCalendarIds = setOf(1L)) }
        loader.load()
        assertEquals(setOf(1L), repository.queriedCalendarIds.last())

        settings.update { it.copy(selectedCalendarIds = null) }
        loader.load()
        assertEquals(setOf(1L, 2L), repository.queriedCalendarIds.last())
    }

    @Test
    fun `look ahead decides how far the agenda reaches`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            eventsResult = CalendarReadResult.Success(
                listOf(
                    event("2026-05-16T09:00:00Z", "2026-05-16T10:00:00Z", "Six days"),
                    event("2026-05-20T09:00:00Z", "2026-05-20T10:00:00Z", "Ten days"),
                    event("2026-06-04T09:00:00Z", "2026-06-04T10:00:00Z", "Twenty-five days"),
                ),
            ),
        )
        for ((days, count) in mapOf(7 to 1, 14 to 2, 30 to 3)) {
            val agenda = agenda(repository, DEFAULTS.copy(lookAheadDays = days))
            assertEquals(count, agenda.occurrences.size)
            assertEquals(days, agenda.lookAheadDays)
            assertFalse(repository.eventRanges.last().endsAt.isBefore(now.plus(Duration.ofDays(days.toLong()))))
        }
    }

    @Test
    fun `without upcoming days only events touching today remain`() = runBlocking {
        val zone = ZoneId.of("America/Los_Angeles") // 05:00 on the 10th
        val today = event("2026-05-11T05:00:00Z", "2026-05-11T09:00:00Z", "Late tonight")
        val tomorrow = event("2026-05-11T08:00:00Z", "2026-05-11T09:00:00Z", "Tomorrow")
        val holiday = event("2026-05-10T00:00:00Z", "2026-05-11T00:00:00Z", "Today off")
            .copy(isAllDay = true)
        val nextHoliday = event("2026-05-11T00:00:00Z", "2026-05-12T00:00:00Z", "Tomorrow off")
            .copy(isAllDay = true)
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            eventsResult = CalendarReadResult.Success(listOf(today, tomorrow, holiday, nextHoliday)),
        )

        val agenda = agenda(repository, DEFAULTS.copy(showUpcomingDays = false), zone)

        assertEquals(listOf("Today off", "Late tonight"), agenda.occurrences.map { it.title })
        assertEquals(null, agenda.lookAheadDays)
    }

    @Test
    fun `all-day events can be hidden`() = runBlocking {
        val timed = event("2026-05-10T13:00:00Z", "2026-05-10T14:00:00Z", "Timed")
        val allDay = event("2026-05-10T00:00:00Z", "2026-05-11T00:00:00Z", "All day")
            .copy(isAllDay = true)
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            eventsResult = CalendarReadResult.Success(listOf(timed, allDay)),
        )

        assertEquals(2, agenda(repository, DEFAULTS).occurrences.size)
        assertEquals(
            listOf("Timed"),
            agenda(repository, DEFAULTS.copy(showAllDayEvents = false)).occurrences.map { it.title },
        )
    }

    @Test
    fun `device zone controls today month and visible query boundaries`() = runBlocking {
        val instant = Instant.parse("2026-05-01T01:00:00Z")
        val zone = ZoneId.of("America/Los_Angeles")
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
        )
        val loader = loader(
            repository = repository,
            clock = Clock.fixed(instant, ZoneOffset.UTC),
            zoneId = zone,
        )

        val result = loader.load() as WidgetLoadState.NoUpcomingEvents

        assertEquals(YearMonth.of(2026, 4), result.snapshot.month.displayedMonth)
        assertEquals(
            WidgetSnapshotFactory.visibleDateRange(YearMonth.of(2026, 4), DayOfWeek.MONDAY)
                .start.atStartOfDay(zone).toInstant(),
            repository.eventRanges.first().startsAt,
        )
    }

    @Test
    fun `provider calls run on injected IO dispatcher`() {
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "widget-test-io")
        }
        executor.asCoroutineDispatcher().use { dispatcher ->
            val repository = FakeCalendarRepository(
                calendarsResult = CalendarReadResult.Success(listOf(calendar)),
            )

            runBlocking { loader(repository, ioDispatcher = dispatcher).load() }

            assertTrue(repository.queryThreads.isNotEmpty())
            assertTrue(repository.queryThreads.all { it.startsWith("widget-test-io") })
            assertFalse(repository.queryThreads.any { it == Thread.currentThread().name })
        }
    }

    @Test
    fun `concurrent loads complete without shared mutable failures`() = runBlocking {
        val repository = FakeCalendarRepository(
            calendarsResult = CalendarReadResult.Success(listOf(calendar)),
        )
        val loader = loader(repository, ioDispatcher = Dispatchers.Default)

        val states = coroutineScope {
            List(20) { async { loader.load() } }.awaitAll()
        }

        assertEquals(20, states.size)
        assertTrue(states.all { it is WidgetLoadState.NoUpcomingEvents })
    }

    private suspend fun agenda(
        repository: FakeCalendarRepository,
        settings: WidgetSettings,
        zoneId: ZoneId = ZoneId.of("UTC"),
    ) = (loader(repository, FakeSettingsRepository(settings), zoneId = zoneId).load() as
        WidgetLoadState.Ready).snapshot.agenda

    private fun loader(
        repository: FakeCalendarRepository,
        settingsRepository: SettingsRepository = FakeSettingsRepository(),
        permissionGranted: Boolean = true,
        clock: Clock = Clock.fixed(now, ZoneOffset.UTC),
        zoneId: ZoneId = ZoneId.of("UTC"),
        ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
    ) = WidgetDataLoader(
        calendarRepository = repository,
        settingsRepository = settingsRepository,
        permissionChecker = CalendarPermissionChecker { permissionGranted },
        clock = clock,
        zoneId = zoneId,
        ioDispatcher = ioDispatcher,
    )

    private fun event(start: String, end: String, title: String = "Real test occurrence") = CalendarEvent(
        eventId = 10,
        originalEventId = 5,
        calendarId = 1,
        title = title,
        startsAt = Instant.parse(start),
        endsAt = Instant.parse(end),
        isAllDay = false,
        eventTimeZone = "UTC",
        calendarColor = 100,
    )

    private class FakeCalendarRepository(
        @Volatile var calendarsResult: CalendarReadResult<List<DeviceCalendar>> =
            CalendarReadResult.Success(emptyList()),
        @Volatile var eventsResult: CalendarReadResult<List<CalendarEvent>> =
            CalendarReadResult.Success(emptyList()),
    ) : CalendarRepository {
        @Volatile var calendarCalls = 0
        @Volatile var eventCalls = 0
        val eventRanges = java.util.Collections.synchronizedList(mutableListOf<CalendarQueryRange>())
        val queriedCalendarIds = java.util.Collections.synchronizedList(mutableListOf<Set<Long>>())
        val queryThreads = java.util.Collections.synchronizedList(mutableListOf<String>())

        override suspend fun calendars(): CalendarReadResult<List<DeviceCalendar>> {
            calendarCalls += 1
            queryThreads += Thread.currentThread().name
            return calendarsResult
        }

        override suspend fun events(
            range: CalendarQueryRange,
        ): CalendarReadResult<List<CalendarEvent>> {
            eventCalls += 1
            eventRanges += range
            queryThreads += Thread.currentThread().name
            return eventsResult
        }

        override suspend fun events(
            range: CalendarQueryRange,
            calendarIds: Set<Long>,
        ): CalendarReadResult<List<CalendarEvent>> {
            eventCalls += 1
            eventRanges += range
            queriedCalendarIds += calendarIds
            queryThreads += Thread.currentThread().name
            return eventsResult
        }

        override suspend fun upcomingEvents(
            limit: Int,
            lookahead: Duration,
        ): CalendarReadResult<List<CalendarEvent>> {
            queryThreads += Thread.currentThread().name
            return eventsResult
        }

        override suspend fun monthIndicators(
            month: YearMonth,
            zoneId: ZoneId,
        ): CalendarReadResult<MonthIndicators> = error("Not used by widget loader")
    }

    private companion object {
        val DEFAULTS = WidgetSettings(selectedCalendarIds = null, firstDayOfWeek = DayOfWeek.MONDAY)
    }
}
