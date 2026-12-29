package com.adioquino.nothingcalendar.settings

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.adioquino.nothingcalendar.R

/** Draws behind the system bars and keeps the content of [view] clear of them. */
internal fun AppCompatActivity.showEdgeToEdge(view: View) {
    enableEdgeToEdge()
    ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
        )
        v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

/** A title with an optional smaller grey line below it. */
internal fun TextView.setRowText(title: CharSequence, detail: CharSequence?) {
    if (detail.isNullOrBlank()) {
        text = title
        return
    }
    val builder = SpannableStringBuilder(title).append('\n')
    val start = builder.length
    builder.append(detail)
    listOf(
        RelativeSizeSpan(DETAIL_SIZE),
        TypefaceSpan("sans-serif"),
        ForegroundColorSpan(context.getColor(R.color.today_widget_text_secondary)),
    ).forEach { builder.setSpan(it, start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    text = builder
}

private const val DETAIL_SIZE = 13f / 15f
