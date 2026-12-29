package com.adioquino.nothingcalendar.theme

import android.content.Context
import android.content.res.Configuration
import com.adioquino.nothingcalendar.R
import com.adioquino.nothingcalendar.widget.agenda.AgendaIndicatorColorResolver
import kotlin.math.roundToInt

/**
 * Colours the app has to work out itself because they depend on the event's calendar. Everything
 * else is set in XML, so the launcher can switch between light and dark on its own.
 */
data class TodayWidgetPalette(
    val card: Int,
    val secondaryText: Int,
    val chipTint: Float,
) {
    fun barColor(calendarColor: Int?): Int =
        AgendaIndicatorColorResolver.resolve(calendarColor, card, secondaryText)

    /** A pale version of the calendar colour: a little of it mixed into the card. */
    fun chipColor(calendarColor: Int?): Int {
        val tint = barColor(calendarColor)
        fun channel(shift: Int): Int {
            val over = (tint shr shift) and 0xFF
            val under = (card shr shift) and 0xFF
            return (over * chipTint + under * (1f - chipTint)).roundToInt() shl shift
        }
        return 0xFF000000.toInt() or channel(16) or channel(8) or channel(0)
    }

    companion object {
        const val DARK_CHIP_TINT = 0.32f
        const val LIGHT_CHIP_TINT = 0.26f

        fun load(context: Context, night: Boolean): TodayWidgetPalette {
            val nightMode = if (night) {
                Configuration.UI_MODE_NIGHT_YES
            } else {
                Configuration.UI_MODE_NIGHT_NO
            }
            val configuration = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
            }
            val themed = context.createConfigurationContext(configuration)
            return TodayWidgetPalette(
                card = themed.getColor(R.color.today_widget_card),
                secondaryText = themed.getColor(R.color.today_widget_text_secondary),
                chipTint = if (night) DARK_CHIP_TINT else LIGHT_CHIP_TINT,
            )
        }
    }
}
