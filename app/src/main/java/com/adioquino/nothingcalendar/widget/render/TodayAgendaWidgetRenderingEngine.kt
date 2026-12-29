package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.navigation.AppNavigation
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshotFactory
import com.adioquino.nothingcalendar.widget.today.TodayAgendaStatus
import com.adioquino.nothingcalendar.widget.today.TodayAgendaDayHeadingFormatter
import com.adioquino.nothingcalendar.widget.today.TodayAgendaGeometryPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaSelectionPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaWidgetPresenter
import com.adioquino.nothingcalendar.widget.today.TodayDatePresenter
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

class TodayAgendaWidgetRenderingEngine(
    private val context: Context,
) : WidgetRenderingEngine {
    override fun render(
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        kind: WidgetKind,
        state: WidgetLoadState,
    ) {
        require(kind == WidgetKind.TODAY_AGENDA) {
            "Today agenda renderer only supports today agenda widgets"
        }
        val sizes = WidgetSizeResolver.resolve(
            appWidgetManager.getAppWidgetOptions(appWidgetId),
            WidgetSize(DEFAULT_WIDTH_DP, DEFAULT_HEIGHT_DP),
        )
        val now = Instant.now()
        ResponsiveRemoteViews.update(appWidgetManager, appWidgetId, sizes) { size ->
            createViews(size, state, now)
        }
    }

    internal fun createViews(size: WidgetSize, state: WidgetLoadState, now: Instant): RemoteViews {
        val zoneId = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val textMeasurer = WidgetTextMeasurer(context)
        val eventFormatter = createTodayAgendaEventFormatter(context)
        val model = TodayAgendaWidgetPresenter(
            datePresenter = TodayDatePresenter(locale, zoneId),
            eventFormatter = eventFormatter,
            selectionPolicy = TodayAgendaSelectionPolicy(zoneId),
            headingFormatter = TodayAgendaDayHeadingFormatter(
                locale, zoneId, context.getString(R.string.widget_tomorrow),
            ),
            zoneId = zoneId,
        ).present(
            state = state,
            loadingSnapshot = WidgetSnapshotFactory.empty(
                now = now,
                zoneId = zoneId,
                firstDayOfWeek = localeFirstDayOfWeek(),
            ),
            now = now,
            availableWidthDp = size.widthDp,
            availableHeightDp = size.heightDp,
            fontScale = context.resources.configuration.fontScale,
            lineMetrics = textMeasurer.lineMetrics(
                TodayAgendaGeometryPolicy.titleTextSizeSp(size.widthDp),
            ),
        )
        val renderer = TodayAgendaRemoteViewsRenderer(context, textMeasurer) { event ->
            AppNavigation.eventPendingIntent(
                context = context,
                eventId = event.eventId,
                startsAt = event.startsAt,
                endsAt = event.endsAt,
            )
        }
        val calendarIntent = AppNavigation.calendarPendingIntent(context, now)
        return RemoteViews(context.packageName, R.layout.widget_today_agenda).apply {
            setOnClickPendingIntent(R.id.widget_root, AppNavigation.settingsPendingIntent(context))
            setOnClickPendingIntent(R.id.today_date_section, calendarIntent)
            setOnClickPendingIntent(R.id.agenda_overflow, calendarIntent)
            renderer.renderFrame(this, model.date, model.geometry)
            if (model.agendaStatus == TodayAgendaStatus.EVENTS) {
                renderer.renderEvents(this, model.agenda, model.geometry)
            } else {
                renderer.renderMessage(this, model.agendaStatus.message(), model.geometry)
            }
        }
    }

    private fun TodayAgendaStatus.message(): String = when (this) {
        TodayAgendaStatus.EMPTY -> context.getString(R.string.widget_today_agenda_empty)
        TodayAgendaStatus.LOADING -> context.getString(R.string.widget_loading_compact)
        TodayAgendaStatus.PERMISSION_DENIED -> {
            context.getString(R.string.widget_calendar_access_required)
        }
        TodayAgendaStatus.NO_CALENDARS -> context.getString(R.string.widget_no_calendars_available)
        TodayAgendaStatus.PROVIDER_FAILURE -> context.getString(R.string.widget_provider_failure)
        TodayAgendaStatus.EVENTS -> error("Event status does not have a message")
    }

    private fun localeFirstDayOfWeek(): DayOfWeek = when (
        WeekFields.of(Locale.getDefault()).firstDayOfWeek
    ) {
        DayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
        else -> DayOfWeek.MONDAY
    }

    private companion object {
        const val DEFAULT_WIDTH_DP = 250
        const val DEFAULT_HEIGHT_DP = 110
    }
}
