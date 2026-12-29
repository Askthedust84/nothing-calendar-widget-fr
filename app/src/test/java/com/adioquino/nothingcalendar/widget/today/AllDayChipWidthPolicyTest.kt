package com.adioquino.nothingcalendar.widget.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllDayChipWidthPolicyTest {
    @Test
    fun `spare room is shared equally`() = assertSplit(120f, 80f, 200f, 110f, 70f)

    @Test
    fun `long names shrink in proportion`() = assertSplit(120f, 80f, 200f, 180f, 120f)

    @Test
    fun `a short name keeps a readable minimum`() = assertSplit(130f, 70f, 200f, 900f, 40f)

    @Test
    fun `the pair always fills the line`() {
        for (first in 20..400 step 20) for (second in 20..400 step 20) {
            val (a, b) = AllDayChipWidthPolicy.split(220f, first.toFloat(), second.toFloat())
            assertEquals(220f, a + b, 0.01f)
            assertTrue(a >= 76.9f && b >= 76.9f)
        }
    }

    private fun assertSplit(
        expectedFirst: Float,
        expectedSecond: Float,
        available: Float,
        first: Float,
        second: Float,
    ) {
        val (a, b) = AllDayChipWidthPolicy.split(available, first, second)
        assertEquals(expectedFirst, a, 0.01f)
        assertEquals(expectedSecond, b, 0.01f)
    }
}
