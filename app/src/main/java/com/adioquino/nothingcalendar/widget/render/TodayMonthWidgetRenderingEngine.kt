package com.adioquino.nothingcalendar.widget.render

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.navigation.AppNavigation
import com.adioquino.nothingcalendar.widget.month.MonthGridPresenter
import com.adioquino.nothingcalendar.widget.month.TodayMonthGeometryPolicy
import com.adioquino.nothingcalendar.widget.month.TodayMonthLineHeights
import com.adioquino.nothingcalendar.widget.month.TodayMonthWidgetPresenter
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.presentation.WidgetSnapshotFactory
import com.adioquino.nothingcalendar.widget.presentation.localeFirstDayOfWeek
import com.adioquino.nothingcalendar.widget.today.TodayAgendaDayHeadingFormatter
import com.adioquino.nothingcalendar.widget.today.TodayAgendaGeometryPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaSelectionPolicy
import com.adioquino.nothingcalendar.widget.today.TodayDatePresenter
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class TodayMonthWidgetRenderingEngine(
    private val context: Context,
) : WidgetRenderingEngine {
    override fun render(
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        state: WidgetLoadState,
    ) {
        val sizes = WidgetSizeResolver.resolve(
            appWidgetManager.getAppWidgetOptions(appWidgetId),
            WidgetSize(DEFAULT_WIDTH_DP, DEFAULT_HEIGHT_DP),
        )
        val now = Instant.now()
        ResponsiveRemoteViews.update(appWidgetManager, appWidgetId, sizes) { size ->
            createViews(size, state, now)
        }
    }

    override fun createViews(size: WidgetSize, state: WidgetLoadState, now: Instant): RemoteViews {
        val zoneId = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val textMeasurer = WidgetTextMeasurer(context)
        val allDayRows = AllDayRowRenderer(context, textMeasurer)
        val titleTextSizeSp = TodayAgendaGeometryPolicy.titleTextSizeSp(size.widthDp)
        val model = TodayMonthWidgetPresenter(
            datePresenter = TodayDatePresenter(locale, zoneId),
            gridPresenter = MonthGridPresenter(locale),
            eventFormatter = createTodayAgendaEventFormatter(context),
            selectionPolicy = TodayAgendaSelectionPolicy(zoneId),
            headingFormatter = TodayAgendaDayHeadingFormatter(
                locale, zoneId, context.getString(R.string.widget_tomorrow),
            ),
            zoneId = zoneId,
        ).present(
            state = state,
            loadingSnapshot = WidgetSnapshotFactory.empty(now, zoneId, localeFirstDayOfWeek()),
            now = now,
            availableWidthDp = size.widthDp,
            availableHeightDp = size.heightDp,
            fontScale = context.resources.configuration.fontScale,
            titleTextSizeSp = titleTextSizeSp,
            lineHeights = TodayMonthLineHeights(
                titleDp = textMeasurer.lineHeightDp(TodayMonthGeometryPolicy.EVENT_TEXT_SIZE_SP),
                timeDp = textMeasurer.lineHeightDp(TodayMonthGeometryPolicy.TIME_TEXT_SIZE_SP),
                allDayDp = textMeasurer.lineHeightDp(TodayMonthGeometryPolicy.ALL_DAY_TEXT_SIZE_SP),
            ),
            fitAllDayRow = { first, second, rowWidthDp ->
                allDayRows.fits(
                    first = first,
                    second = second,
                    textSizeSp = TodayMonthGeometryPolicy.ALL_DAY_TEXT_SIZE_SP,
                    rowWidthPx = rowWidthDp * context.resources.displayMetrics.density,
                )
            },
        )
        val renderer = TodayMonthRemoteViewsRenderer(context, textMeasurer, allDayRows) { event ->
            AppNavigation.eventPendingIntent(
                context = context,
                eventId = event.eventId,
                startsAt = event.startsAt,
                endsAt = event.endsAt,
            )
        }
        val calendarIntent = AppNavigation.calendarPendingIntent(context, now)
        return RemoteViews(context.packageName, R.layout.widget_today_month).apply {
            setOnClickPendingIntent(R.id.widget_root, AppNavigation.settingsPendingIntent(context))
            setOnClickPendingIntent(R.id.today_date_section, calendarIntent)
            setOnClickPendingIntent(R.id.month_section, calendarIntent)
            setOnClickPendingIntent(R.id.agenda_overflow, calendarIntent)
            renderer.render(this, model)
        }
    }

    private companion object {
        const val DEFAULT_WIDTH_DP = 250
        const val DEFAULT_HEIGHT_DP = 110
    }
}
