package com.luminalabs.datestamp.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Every date we could find for one photo, as raw values. */
data class RawDateFields(
    val original: String? = null,
    val originalSubSec: String? = null,
    val originalOffset: String? = null,
    val digitized: String? = null,
    val digitizedSubSec: String? = null,
    val digitizedOffset: String? = null,
    val dateTime: String? = null,
    val dateTimeSubSec: String? = null,
    val dateTimeOffset: String? = null,
    /** MediaStore DATE_TAKEN, epoch milliseconds. */
    val galleryTakenMillis: Long? = null,
    /** Last-modified time, epoch milliseconds. */
    val fileModifiedMillis: Long? = null,
)

/**
 * Picks the best date for a photo, in [DateSource] order. EXIF dates stay as the
 * camera's local time. Epoch-based fallbacks are shown in [zone], the phone's zone,
 * because that is the only zone we know for them.
 */
object DateResolver {

    /** 1 Jan 1971: anything earlier in an epoch field is an unset clock, not a date. */
    private const val MIN_EPOCH_MILLIS = 31_536_000_000L

    fun resolve(raw: RawDateFields, zone: ZoneId): TakenDate? {
        exif(raw.original, raw.originalSubSec, raw.originalOffset, DateSource.CAMERA)?.let { return it }
        exif(raw.digitized, raw.digitizedSubSec, raw.digitizedOffset, DateSource.DIGITIZED)?.let { return it }
        exif(raw.dateTime, raw.dateTimeSubSec, raw.dateTimeOffset, DateSource.EDITED)?.let { return it }
        epoch(raw.galleryTakenMillis, zone, DateSource.GALLERY)?.let { return it }
        epoch(raw.fileModifiedMillis, zone, DateSource.FILE)?.let { return it }
        return null
    }

    private fun exif(value: String?, subSec: String?, offset: String?, source: DateSource): TakenDate? {
        val local = ExifDateParser.parseDateTime(value, subSec) ?: return null
        return TakenDate(local, source, ExifDateParser.parseOffset(offset))
    }

    private fun epoch(millis: Long?, zone: ZoneId, source: DateSource): TakenDate? {
        if (millis == null || millis < MIN_EPOCH_MILLIS) return null
        val local = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        return TakenDate(local, source, zone.rules.getOffset(Instant.ofEpochMilli(millis)))
    }
}
