package com.adioquino.nothingcalendar.settings

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout
import com.adioquino.nothingcalendar.widget.presentation.WidgetLoadState
import com.adioquino.nothingcalendar.widget.render.WidgetKind
import com.adioquino.nothingcalendar.widget.render.WidgetRenderingEngine
import com.adioquino.nothingcalendar.widget.render.WidgetSize
import java.time.Instant

/** Shows a widget exactly as the home screen would, but only to look at. */
class WidgetPreviewFrame(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {
    init {
        descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    private var content: Content? = null

    fun show(kind: WidgetKind, state: WidgetLoadState, now: Instant) {
        content = Content(kind, state, now)
        render()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        // Views added during a layout pass would not be laid out themselves.
        post(::render)
    }

    private fun render() {
        val (kind, state, now) = content ?: return
        val density = resources.displayMetrics.density
        val size = WidgetSize((width / density).toInt(), (height / density).toInt())
        if (!size.isValid()) return
        // An activity would inflate AppCompat views, which widgets are not allowed to use.
        val plainContext = context.applicationContext
            .createConfigurationContext(resources.configuration)
        val views = WidgetRenderingEngine.create(plainContext, kind).createViews(size, state, now)
        removeAllViews()
        addView(views.apply(plainContext, this))
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    private data class Content(val kind: WidgetKind, val state: WidgetLoadState, val now: Instant)
}
