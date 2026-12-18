package com.luminalabs.datestamp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class DateResolverTest {
    private val karachi = ZoneId.of("Asia/Karachi")

    @Test fun cameraDateWinsOverEverything() {
        val result = DateResolver.resolve(
            RawDateFields(
                original = "2021:03:12 14:05:09",
                originalOffset = "+01:00",
                digitized = "2022:01:01 00:00:00",
                dateTime = "2024:06:06 06:06:06",
                galleryTakenMillis = 1_700_000_000_000,
                fileModifiedMillis = 1_700_000_000_000,
            ),
            karachi,
        )!!
        assertEquals(DateSource.CAMERA, result.source)
        // Local time is kept as the camera recorded it, not shifted to the phone's zone.
        assertEquals(LocalDateTime.of(2021, 3, 12, 14, 5, 9), result.local)
        assertEquals(ZoneOffset.ofHours(1), result.offset)
    }

    @Test fun brokenOriginalFallsBackToDigitized() {
        val result = DateResolver.resolve(
            RawDateFields(original = "0000:00:00 00:00:00", digitized = "1998:08:20 10:00:00"),
            karachi,
        )!!
        assertEquals(DateSource.DIGITIZED, result.source)
        assertEquals(false, result.source.isEstimate)
    }

    @Test fun editedDateIsAnEstimate() {
        val result = DateResolver.resolve(RawDateFields(dateTime = "2024:06:06 06:06:06"), karachi)!!
        assertEquals(DateSource.EDITED, result.source)
        assertEquals(true, result.source.isEstimate)
    }

    @Test fun galleryDateUsesPhoneZone() {
        // 2023-11-14T22:13:20Z is 2023-11-15 03:13:20 in Karachi (UTC+5).
        val result = DateResolver.resolve(RawDateFields(galleryTakenMillis = 1_700_000_000_000), karachi)!!
        assertEquals(DateSource.GALLERY, result.source)
        assertEquals(LocalDateTime.of(2023, 11, 15, 3, 13, 20), result.local)
        assertEquals(ZoneOffset.ofHours(5), result.offset)
    }

    @Test fun unsetClockIsIgnored() {
        val result = DateResolver.resolve(
            RawDateFields(galleryTakenMillis = 0, fileModifiedMillis = 1_600_000_000_000),
            karachi,
        )!!
        assertEquals(DateSource.FILE, result.source)
    }

    @Test fun nothingFound() = assertNull(DateResolver.resolve(RawDateFields(), karachi))
}
