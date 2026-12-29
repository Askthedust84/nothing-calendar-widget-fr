package com.adioquino.nothingcalendar.widget.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixDigitsTest {
    @Test
    fun `all ten digits are distinct 5x7 patterns`() {
        val patterns = ('0'..'9').map(DotMatrixDigits::pattern)

        assertEquals(10, patterns.distinct().size)
        patterns.forEach { rows ->
            assertEquals(DotMatrixDigits.ROWS, rows.size)
            assertTrue(rows.all { it.length == DotMatrixDigits.COLUMNS && it.all { c -> c in "01" } })
        }
    }
}
