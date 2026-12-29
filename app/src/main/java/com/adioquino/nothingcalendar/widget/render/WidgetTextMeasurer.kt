package com.adioquino.nothingcalendar.widget.render

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import com.adioquino.nothingcalendar.widget.today.TodayAgendaGeometryPolicy
import com.adioquino.nothingcalendar.widget.today.TodayAgendaLineMetrics
import kotlin.math.ceil

class WidgetTextMeasurer(context: Context) {
    private val displayMetrics = context.resources.displayMetrics

    fun lineMetrics(titleTextSizeSp: Float) = TodayAgendaLineMetrics(
        titleLineHeightDp = lineHeightDp(paint(titleTextSizeSp)),
        secondaryLineHeightDp = lineHeightDp(
            paint(TodayAgendaGeometryPolicy.SECONDARY_TEXT_SIZE_SP),
        ),
        dateLabelLineHeightDp = lineHeightDp(
            paint(TodayAgendaGeometryPolicy.DATE_LABEL_TEXT_SIZE_SP),
        ),
    )

    fun chipTitleWidthPx(title: String): Float =
        paint(TodayAgendaGeometryPolicy.SECONDARY_TEXT_SIZE_SP).measureText(title)

    private fun paint(textSizeSp: Float) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            textSizeSp,
            displayMetrics,
        )
    }

    private fun lineHeightDp(paint: Paint): Int = with(paint.fontMetrics) {
        ceil((descent - ascent) / displayMetrics.density).toInt().coerceAtLeast(1)
    }
}
