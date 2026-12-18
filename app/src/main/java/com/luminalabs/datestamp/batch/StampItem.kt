package com.luminalabs.datestamp.batch

import android.net.Uri
import java.time.LocalDateTime

/**
 * One photo to stamp, with the date already decided (from the photo, or typed in by the
 * user for photos with none).
 *
 * @param hasTime false for a typed-in date: there is no real time to print.
 * @param takenEpochMillis the moment for the copy's MediaStore DATE_TAKEN, so the copy
 *   sorts next to its original in the gallery.
 */
data class StampItem(
    val uri: Uri,
    val date: LocalDateTime,
    val hasTime: Boolean,
    val takenEpochMillis: Long,
)
