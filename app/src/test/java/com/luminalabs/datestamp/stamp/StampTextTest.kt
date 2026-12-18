package com.luminalabs.datestamp.stamp

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class StampTextTest {

    private val march = LocalDateTime.of(2021, 3, 7, 9, 5)
    private val dec = LocalDateTime.of(1998, 12, 18, 14, 30)

    @Test fun classicYmdBlankPadsSingleDigits() {
        assertEquals("'21 !3 !7", StampText.of(StampLook.CLASSIC, StampOrder.YMD, false, march))
    }

    @Test fun classicOrders() {
        assertEquals("'98 12 18", StampText.of(StampLook.CLASSIC, StampOrder.YMD, false, dec))
        assertEquals("12 18 '98", StampText.of(StampLook.RED, StampOrder.MDY, false, dec))
        assertEquals("18 12 '98", StampText.of(StampLook.AMBER, StampOrder.DMY, false, dec))
    }

    @Test fun timeIsZeroPadded() {
        assertEquals("'21 !3 !7  09:05", StampText.of(StampLook.BLOOM, StampOrder.YMD, true, march))
    }

    @Test fun alphaSpellsMonth() {
        assertEquals("DEC 18 '98", StampText.of(StampLook.ALPHA, StampOrder.MDY, false, dec))
        assertEquals("!7 MAR '21", StampText.of(StampLook.ALPHA, StampOrder.DMY, false, march))
    }

    @Test fun monoUsesFullYear() {
        assertEquals("1998.12.18", StampText.of(StampLook.TYPED, StampOrder.YMD, false, dec))
        assertEquals("03.07.2021  09:05", StampText.of(StampLook.PRINT, StampOrder.MDY, true, march))
        assertEquals("07.03.2021", StampText.of(StampLook.TYPED, StampOrder.DMY, false, march))
    }

    @Test fun yearBefore2000WrapsToTwoDigits() {
        val d = LocalDateTime.of(2005, 1, 1, 0, 0)
        assertEquals("'05 !1 !1", StampText.of(StampLook.CLASSIC, StampOrder.YMD, false, d))
    }

    @Test fun serifFollowsLocale() {
        assertEquals("December 18, 1998", StampText.of(StampLook.SERIF, StampOrder.DMY, false, dec, Locale.US))
    }

    @Test fun idsRoundTrip() {
        StampLook.entries.forEach { assertEquals(it, StampLook.fromId(it.id)) }
        assertEquals(StampLook.CLASSIC, StampLook.fromId("gone"))
        assertEquals(StampCorner.BOTTOM_RIGHT, StampCorner.fromId(null))
    }
}
