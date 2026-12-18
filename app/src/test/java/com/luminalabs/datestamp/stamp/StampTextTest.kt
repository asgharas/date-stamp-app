package com.luminalabs.datestamp.stamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class StampTextTest {

    private val march = LocalDateTime.of(2021, 3, 7, 9, 5)
    private val dec = LocalDateTime.of(1998, 12, 18, 14, 30)

    private fun text(
        font: StampFont = StampFont.LCD,
        style: DateStyle = DateStyle.CAMERA,
        order: StampOrder = StampOrder.YMD,
        time: TimeMode = TimeMode.OFF,
        hour12: Boolean = false,
        date: LocalDateTime = dec,
        hasTime: Boolean = true,
    ) = StampText.of(font, style, order, time, hour12, date, hasTime, Locale.US)

    @Test fun cameraPadsSingleDigitsWithBlankCells() {
        assertEquals("'21 !3 !7", text(date = march))
    }

    @Test fun cameraOrders() {
        assertEquals("'98 12 18", text())
        assertEquals("12 18 '98", text(order = StampOrder.MDY))
        assertEquals("18 12 '98", text(order = StampOrder.DMY))
    }

    @Test fun cameraWithoutSegmentsDropsTheLeadingZero() {
        assertEquals("'21 3 7", text(font = StampFont.DIGICAM, date = march))
    }

    @Test fun shortDotsPadWithBlankOrZero() {
        assertEquals("21.!3.!7", text(style = DateStyle.SHORT_DOTS, date = march))
        assertEquals("21.03.07", text(font = StampFont.LAB, style = DateStyle.SHORT_DOTS, date = march))
    }

    @Test fun fullYearStyles() {
        assertEquals("1998.12.18", text(font = StampFont.LAB, style = DateStyle.DOTS))
        assertEquals("12-18-1998", text(font = StampFont.LAB, style = DateStyle.DASHES, order = StampOrder.MDY))
        assertEquals("07/03/2021", text(font = StampFont.LAB, style = DateStyle.SLASHES, order = StampOrder.DMY, date = march))
    }

    @Test fun sevenSegmentHasNoSlashSoSlashesBecomeDashes() {
        assertEquals("1998-12-18", text(style = DateStyle.SLASHES))
    }

    @Test fun sevenSegmentCannotSpellSoMonthFallsBackToCamera() {
        assertEquals("'98 12 18", text(style = DateStyle.MONTH))
        assertEquals("'98 12 18", text(style = DateStyle.WORDS))
    }

    @Test fun fourteenSegmentSpellsMonth() {
        assertEquals("DEC 18 '98", text(font = StampFont.ALPHA, style = DateStyle.MONTH, order = StampOrder.MDY))
        assertEquals("!7 MAR '21", text(font = StampFont.ALPHA, style = DateStyle.MONTH, order = StampOrder.DMY, date = march))
        assertEquals("'98 DEC 18", text(font = StampFont.ALPHA, style = DateStyle.WORDS))
    }

    @Test fun monthInOtherFontsUsesLanguage() {
        assertEquals("7 MAR '21", text(font = StampFont.TYPEWRITER, style = DateStyle.MONTH, order = StampOrder.DMY, date = march))
    }

    @Test fun wordsFollowLocale() {
        assertEquals("December 18, 1998", text(font = StampFont.CAPTION, style = DateStyle.WORDS))
        assertEquals("Friday, December 18, 1998", text(font = StampFont.CAPTION, style = DateStyle.WEEKDAY))
    }

    @Test fun capsOnlyFontsPrintCapitals() {
        assertEquals("DECEMBER 18, 1998", text(font = StampFont.POSTER, style = DateStyle.WORDS))
    }

    @Test fun timeWithDate() {
        assertEquals("'21 !3 !7  09:05", text(date = march, time = TimeMode.WITH_DATE))
        assertEquals("December 18, 1998, 14:30", text(font = StampFont.CAPTION, style = DateStyle.WORDS, time = TimeMode.WITH_DATE))
    }

    @Test fun timeOnly() {
        assertEquals("09:05", text(date = march, time = TimeMode.ONLY))
    }

    @Test fun twelveHourNeedsLetters() {
        // DSEG7 can't spell AM or PM, so it keeps 24 hours.
        assertEquals("14:30", text(time = TimeMode.ONLY, hour12 = true))
        assertEquals("!9:05 AM", text(font = StampFont.ALPHA, date = march, time = TimeMode.ONLY, hour12 = true))
        assertEquals("!2:30 PM", text(font = StampFont.ALPHA, time = TimeMode.ONLY, hour12 = true))
        val typed = text(font = StampFont.TYPEWRITER, time = TimeMode.ONLY, hour12 = true)
        assertTrue(typed, typed.startsWith("2:30") && typed.endsWith("PM"))
    }

    @Test fun noTimeKnownPrintsTheDateOnly() {
        assertEquals("'98 12 18", text(time = TimeMode.ONLY, hasTime = false))
        assertEquals("'98 12 18", text(time = TimeMode.WITH_DATE, hasTime = false))
    }

    @Test fun yearWrapsToTwoDigits() {
        assertEquals("'05 !1 !1", text(date = LocalDateTime.of(2005, 1, 1, 0, 0)))
    }

    @Test fun settingsOverloadMatches() {
        val s = StampSettings().withLook(StampLook.ALPHA).copy(order = StampOrder.MDY)
        assertEquals("DEC 18 '98", StampText.of(s, dec, hasTime = true, locale = Locale.US))
    }
}
