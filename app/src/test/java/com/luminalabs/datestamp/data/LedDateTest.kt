package com.luminalabs.datestamp.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class LedDateTest {

    @Test fun classicPadsSingleDigitsWithBlankCells() {
        assertEquals("21 !3 !9", LedDate.classic(LocalDateTime.of(2021, 3, 9, 10, 0)))
        assertEquals("05 12 25", LedDate.classic(LocalDateTime.of(2005, 12, 25, 10, 0)))
        assertEquals("00 !1 !1", LedDate.classic(LocalDateTime.of(2000, 1, 1, 0, 0)))
    }

    @Test fun digitsStayLatinInAnyLocale() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            assertEquals("21 !3 !9", LedDate.classic(LocalDateTime.of(2021, 3, 9, 10, 0)))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test fun ghostLightsEverySegment() {
        assertEquals("88 88 88", LedDate.ghostOf("21 !3 !9"))
        assertEquals("88 88 88", LedDate.ghostOf(LedDate.UNKNOWN))
    }
}
