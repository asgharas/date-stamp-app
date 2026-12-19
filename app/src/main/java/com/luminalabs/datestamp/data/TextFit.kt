package com.luminalabs.datestamp.data

/** Picks a text size that fits a width, for one-line titles that must not be cut short. */
object TextFit {

    /**
     * The largest size from [max] down to [min], in [step]s, at which [widthAt] is no wider
     * than [available]. If even [min] is too wide, returns [min] (the caller ellipsizes).
     */
    fun largestFitting(available: Int, max: Float, min: Float, step: Float, widthAt: (Float) -> Int): Float {
        require(step > 0f && min <= max) { "step must be positive and min <= max" }
        var size = max
        while (size > min && widthAt(size) > available) size -= step
        return size.coerceAtLeast(min)
    }
}
