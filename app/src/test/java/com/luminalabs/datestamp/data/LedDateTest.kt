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

    /**
     * The ghost layer and the lit date are drawn at one origin, so every lit cell must sit on
     * a ghost cell of the same width: same length, and the gaps and the year tick in the same
     * places. (Digits, "!" and "-" are all one cell wide in DSEG7; " " is a narrow gap.)
     */
    @Test fun ghostLinesUpCellForCellWithTheLitDate() {
        val dates = listOf(
            LocalDateTime.of(1998, 1, 1, 0, 0),
            LocalDateTime.of(2021, 3, 9, 10, 0),
            LocalDateTime.of(2005, 12, 25, 10, 0),
        )
        for (d in dates) {
            val lit = "'" + LedDate.classic(d)
            val ghost = LedDate.ghostOf(lit)
            assertEquals(lit.length, ghost.length)
            lit.forEachIndexed { i, c ->
                val cell = c.isDigit() || c == '!' || c == '-'
                if (cell) assertEquals('8', ghost[i]) else assertEquals(c, ghost[i])
            }
        }
        val unknown = LedDate.ghostOf(LedDate.UNKNOWN)
        assertEquals(LedDate.UNKNOWN.length, unknown.length)
        assertEquals("88 88 88", unknown)
    }
}
