package com.luminalabs.datestamp.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TextFitTest {

    /** A title as wide as 10 px per sp, like a 16-letter caps name at a large font scale. */
    private val tenPerSp: (Float) -> Int = { sp -> (sp * 10).toInt() }

    @Test
    fun keepsTheFullSizeWhenItFits() {
        assertEquals(17f, TextFit.largestFitting(400, 17f, 11f, 0.5f, tenPerSp), 0f)
    }

    @Test
    fun stepsDownToTheLargestSizeThatFits() {
        // 332 dp phone, menu and margins leave 140 px: 14 sp is the first size that fits.
        assertEquals(14f, TextFit.largestFitting(140, 17f, 11f, 0.5f, tenPerSp), 0f)
    }

    @Test
    fun stopsAtTheMinimumWhenNothingFits() {
        assertEquals(11f, TextFit.largestFitting(50, 17f, 11f, 0.5f, tenPerSp), 0f)
    }

    @Test
    fun exactFitCounts() {
        assertEquals(15f, TextFit.largestFitting(150, 17f, 11f, 0.5f, tenPerSp), 0f)
    }
}
