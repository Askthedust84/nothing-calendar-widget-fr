package com.adioquino.nothingcalendar.widget.today

/** Splits one line between two chips so they always fill it, giving longer names more room. */
object AllDayChipWidthPolicy {
    fun split(availableWidth: Float, firstNatural: Float, secondNatural: Float): Pair<Float, Float> {
        require(firstNatural > 0f && secondNatural > 0f) { "Natural widths must be positive" }
        val available = availableWidth.coerceAtLeast(0f)
        val natural = firstNatural + secondNatural
        val first = if (natural <= available) {
            firstNatural + (available - natural) / 2f
        } else {
            available * firstNatural / natural
        }.coerceIn(available * MIN_FRACTION, available * (1f - MIN_FRACTION))
        return first to available - first
    }

    private const val MIN_FRACTION = 0.35f
}
