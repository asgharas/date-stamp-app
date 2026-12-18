package com.luminalabs.datestamp.ui.pick

import android.content.Context
import android.icu.text.DateFormat
import androidx.annotation.StringRes
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.data.DateSource
import com.luminalabs.datestamp.data.TakenDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Human-readable date for the details sheet and screen readers, in the user's locale
 * and their 12/24-hour setting ("Saturday, 12 March 2021, 14:05").
 *
 * ICU skeletons (API 24+) let the locale choose order, separators and day-period words.
 * The photo's wall-clock time is shown as recorded; the device zone is used only to
 * build an instant for the formatter, which formats back in that same zone.
 */
object DateLabels {

    fun full(context: Context, date: LocalDateTime): String =
        format(context, date, if (is24h(context)) "yMMMMEEEEdHHmm" else "yMMMMEEEEdhhmma")

    fun short(context: Context, date: LocalDateTime): String =
        format(context, date, "yMMMd")

    private fun format(context: Context, date: LocalDateTime, skeleton: String): String {
        val locale: Locale = context.resources.configuration.locales[0]
        val instant = date.atZone(ZoneId.systemDefault()).toInstant()
        return DateFormat.getInstanceForSkeleton(skeleton, locale).format(Date.from(instant))
    }

    private fun is24h(context: Context) = android.text.format.DateFormat.is24HourFormat(context)

    @StringRes
    fun sourceTitle(source: DateSource): Int = when (source) {
        DateSource.CAMERA -> R.string.source_camera_title
        DateSource.DIGITIZED -> R.string.source_digitized_title
        DateSource.EDITED -> R.string.source_edited_title
        DateSource.GALLERY -> R.string.source_gallery_title
        DateSource.FILE -> R.string.source_file_title
    }

    @StringRes
    fun sourceBody(source: DateSource): Int = when (source) {
        DateSource.CAMERA -> R.string.source_camera_body
        DateSource.DIGITIZED -> R.string.source_digitized_body
        DateSource.EDITED -> R.string.source_edited_body
        DateSource.GALLERY -> R.string.source_gallery_body
        DateSource.FILE -> R.string.source_file_body
    }

    /** TakenDate offsets print as "+05:00"; "Z" reads badly, so UTC shows as "+00:00". */
    fun offsetLabel(taken: TakenDate): String? =
        taken.offset?.id?.let { if (it == "Z") "+00:00" else it }
}
