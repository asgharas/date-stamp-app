package com.luminalabs.datestamp.data

import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Where a photo's date came from, most trustworthy first.
 * The order is the fallback order used by [DateResolver].
 */
enum class DateSource(
    /** The date is stored inside the photo file itself (EXIF). */
    val isInsidePhoto: Boolean,
    /** The date may not be the day the photo was taken; the UI marks it as estimated. */
    val isEstimate: Boolean,
) {
    /** EXIF DateTimeOriginal: the moment the shutter was pressed. */
    CAMERA(isInsidePhoto = true, isEstimate = false),

    /** EXIF DateTimeDigitized: when a film photo was scanned (equals CAMERA on phones). */
    DIGITIZED(isInsidePhoto = true, isEstimate = false),

    /** EXIF DateTime: the last time an app saved the file. Editors overwrite it. */
    EDITED(isInsidePhoto = true, isEstimate = true),

    /** MediaStore DATE_TAKEN: the gallery's own record when the file carries no EXIF date. */
    GALLERY(isInsidePhoto = false, isEstimate = true),

    /** Last-modified time of the file: often a download or copy date. */
    FILE(isInsidePhoto = false, isEstimate = true),
}

/**
 * A photo's date as the camera showed it: wall-clock time where it was taken.
 * Film date backs stamped local time, so this keeps local time and never shifts
 * it to the phone's current time zone. [offset] is kept when the camera recorded it.
 */
data class TakenDate(
    val local: LocalDateTime,
    val source: DateSource,
    val offset: ZoneOffset? = null,
)
