package com.adioquino.nothingcalendar.widget.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.annotation.VisibleForTesting
import kotlin.math.ceil

/** Draws numbers as round dots on a 5x7 grid. */
object DotMatrixDigits {
    /** White dots on transparent, at least [minWidthDp] wide; the layout tints it for the theme. */
    fun render(context: Context, text: String, heightDp: Float, minWidthDp: Int): Bitmap {
        val metrics = context.resources.displayMetrics
        val pitch = heightDp * metrics.density / ROWS
        val dotsWide = text.length * (COLUMNS + 1) - 1
        val width = maxOf(ceil(dotsWide * pitch).toInt(), (minWidthDp * metrics.density).toInt())
        val bitmap = Bitmap.createBitmap(
            metrics,
            width.coerceAtLeast(1),
            ceil(ROWS * pitch).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        text.forEachIndexed { index, digit ->
            pattern(digit).forEachIndexed { row, dots ->
                dots.forEachIndexed { column, dot ->
                    if (dot == '1') {
                        canvas.drawCircle(
                            (index * (COLUMNS + 1) + column + 0.5f) * pitch,
                            (row + 0.5f) * pitch,
                            DOT_RADIUS * pitch,
                            paint,
                        )
                    }
                }
            }
        }
        return bitmap
    }

    @VisibleForTesting
    internal fun pattern(digit: Char): List<String> {
        require(digit in '0'..'9') { "Only the digits 0 to 9 can be drawn" }
        return PATTERNS[digit - '0']
    }

    internal const val COLUMNS = 5
    internal const val ROWS = 7
    private const val DOT_RADIUS = 0.43f

    private val PATTERNS = listOf(
        "01110 10001 10001 10001 10001 10001 01110",
        "00100 01100 00100 00100 00100 00100 01110",
        "01110 10001 00001 00110 01000 10000 11111",
        "01110 10001 00001 00110 00001 10001 01110",
        "00010 00110 01010 10010 11111 00010 00010",
        "11111 10000 11110 00001 00001 10001 01110",
        "01110 10000 10000 11110 10001 10001 01110",
        "11111 00001 00010 00100 00100 00100 00100",
        "01110 10001 10001 01110 10001 10001 01110",
        "01110 10001 10001 01111 00001 00001 01110",
    ).map { it.split(' ') }
}
