package com.adioquino.nothingcalendar.widget.render

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetKindTest {
    @Test
    fun `defines only Today Agenda`() {
        assertEquals(2, WidgetKind.entries.size)
        assertEquals(2, WidgetKind.entries.map(WidgetKind::provider).toSet().size)
    }
}
