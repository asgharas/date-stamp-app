package com.luminalabs.datestamp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ExifDateParserTest {

    @Test fun standardExifForm() =
        assertEquals(LocalDateTime.of(2021, 3, 12, 14, 5, 9), ExifDateParser.parseDateTime("2021:03:12 14:05:09"))

    @Test fun dashesAndTSeparator() =
        assertEquals(LocalDateTime.of(2021, 3, 12, 14, 5, 9), ExifDateParser.parseDateTime("2021-03-12T14:05:09"))

    @Test fun missingSecondsAndTrailingNuls() =
        assertEquals(LocalDateTime.of(2019, 12, 1, 8, 30), ExifDateParser.parseDateTime("2019:12:01 08:30\u0000\u0000"))

    @Test fun dateOnly() =
        assertEquals(LocalDateTime.of(2005, 7, 4, 0, 0), ExifDateParser.parseDateTime("2005:07:04"))

    @Test fun placeholdersMeanUnknown() {
        assertNull(ExifDateParser.parseDateTime("0000:00:00 00:00:00"))
        assertNull(ExifDateParser.parseDateTime("    :  :     :  :  "))
        assertNull(ExifDateParser.parseDateTime(""))
        assertNull(ExifDateParser.parseDateTime(null))
    }

    @Test fun impossibleDatesAreRejected() {
        assertNull(ExifDateParser.parseDateTime("2021:02:30 10:00:00"))
        assertNull(ExifDateParser.parseDateTime("2021:13:01 10:00:00"))
        assertNull(ExifDateParser.parseDateTime("2021:01:01 25:00:00"))
        assertNull(ExifDateParser.parseDateTime("1700:01:01 10:00:00"))
    }

    @Test fun subSecondsBecomeNanos() {
        assertEquals(500_000_000, ExifDateParser.parseNanos("5"))
        assertEquals(123_000_000, ExifDateParser.parseNanos("123"))
        assertEquals(0, ExifDateParser.parseNanos(null))
        assertEquals(0, ExifDateParser.parseNanos("  "))
        assertEquals(
            LocalDateTime.of(2021, 3, 12, 14, 5, 9, 250_000_000),
            ExifDateParser.parseDateTime("2021:03:12 14:05:09", "25"),
        )
    }

    @Test fun offsets() {
        assertEquals(ZoneOffset.ofHours(5), ExifDateParser.parseOffset("+05:00"))
        assertEquals(ZoneOffset.ofHoursMinutes(-3, -30), ExifDateParser.parseOffset("-03:30"))
        assertEquals(ZoneOffset.ofHoursMinutes(5, 45), ExifDateParser.parseOffset("+0545"))
        assertNull(ExifDateParser.parseOffset("   :  "))
        assertNull(ExifDateParser.parseOffset("+25:00"))
        assertNull(ExifDateParser.parseOffset(null))
    }
}
