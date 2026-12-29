package com.adioquino.nothingcalendar.settings

import android.content.Context
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.presentation.WidgetAgendaOccurrence
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshotFactory
import com.adioquino.nothingcalendar.widget.presentation.localeFirstDayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Example events for the previews, until the app may read the real ones. */
internal object SampleEvents {
    fun state(context: Context, now: Instant): WidgetLoadState {
        val thisHour = now.truncatedTo(ChronoUnit.HOURS)
        val occurrences = listOf(
            sample(1, context.getString(R.string.sample_event_1), thisHour, 1, 0xFF4285F4),
            sample(2, context.getString(R.string.sample_event_2), thisHour.plusHours(2), 1, 0xFF1FA463),
            sample(3, context.getString(R.string.sample_event_3), thisHour.plusHours(4), 2, 0xFFFF7537),
        )
        val empty = WidgetSnapshotFactory.empty(now, ZoneId.systemDefault(), localeFirstDayOfWeek())
        return WidgetLoadState.Ready(
            empty.copy(
                agenda = empty.agenda.copy(
                    occurrences = occurrences,
                    totalEligibleEvents = occurrences.size,
                ),
            ),
        )
    }

    private fun Instant.plusHours(hours: Long) = plus(Duration.ofHours(hours))

    private fun sample(id: Long, title: String, start: Instant, hours: Long, color: Long) =
        WidgetAgendaOccurrence(
            eventId = id,
            occurrenceId = "sample-$id",
            title = title,
            startsAt = start,
            endsAt = start.plusHours(hours),
            isAllDay = false,
            calendarColor = color.toInt(),
            isOngoing = false,
        )
}
