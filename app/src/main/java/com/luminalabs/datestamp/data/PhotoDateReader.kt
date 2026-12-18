package com.luminalabs.datestamp.data

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * Reads the date a photo was taken, entirely on the device.
 *
 * EXIF is read through a file descriptor first: ExifInterface can then seek, which HEIC/HEIF
 * and some RAW containers need. A plain stream is the fallback for providers that only
 * hand out pipes. Gallery and file dates are only consulted when the photo has no EXIF date.
 */
class PhotoDateReader(private val resolver: ContentResolver) {

    sealed interface Result {
        data class Found(val date: TakenDate) : Result
        /** The photo opened, but no date exists anywhere. */
        data object NoDate : Result
        /** The photo can no longer be opened (deleted, or access ended). */
        data object Unreadable : Result
    }

    suspend fun read(uri: Uri, zone: ZoneId = ZoneId.systemDefault()): Result =
        withContext(Dispatchers.IO) {
            if (!canOpen(uri)) return@withContext Result.Unreadable
            readDate(uri, zone)?.let { Result.Found(it) } ?: Result.NoDate
        }

    private fun canOpen(uri: Uri): Boolean = try {
        resolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    private fun readDate(uri: Uri, zone: ZoneId): TakenDate? {
            val exif = openExif(uri)
            val raw = RawDateFields(
                original = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
                originalSubSec = exif?.getAttribute(ExifInterface.TAG_SUBSEC_TIME_ORIGINAL),
                originalOffset = exif?.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL),
                digitized = exif?.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
                digitizedSubSec = exif?.getAttribute(ExifInterface.TAG_SUBSEC_TIME_DIGITIZED),
                digitizedOffset = exif?.getAttribute(ExifInterface.TAG_OFFSET_TIME_DIGITIZED),
                dateTime = exif?.getAttribute(ExifInterface.TAG_DATETIME),
                dateTimeSubSec = exif?.getAttribute(ExifInterface.TAG_SUBSEC_TIME),
                dateTimeOffset = exif?.getAttribute(ExifInterface.TAG_OFFSET_TIME),
            )
            val fromExif = DateResolver.resolve(raw, zone)
            if (fromExif != null) return fromExif

            // No date inside the file: ask the gallery, then the file system.
            return DateResolver.resolve(
                raw.copy(
                    galleryTakenMillis = queryLong(uri, MediaStore.Images.ImageColumns.DATE_TAKEN),
                    fileModifiedMillis = fileModifiedMillis(uri),
                ),
                zone,
            )
    }

    private fun openExif(uri: Uri): ExifInterface? {
        try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                return ExifInterface(pfd.fileDescriptor)
            }
        } catch (_: Exception) {
            // Fall through to the stream path.
        }
        return try {
            resolver.openInputStream(uri)?.use { ExifInterface(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun fileModifiedMillis(uri: Uri): Long? {
        // MediaStore keeps seconds; documents providers keep milliseconds.
        queryLong(uri, MediaStore.MediaColumns.DATE_MODIFIED)?.let { return it * 1000L }
        return queryLong(uri, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
    }

    /** One column per query: providers reject the whole query if any column is unknown. */
    private fun queryLong(uri: Uri, column: String): Long? = try {
        resolver.query(uri, arrayOf(column), null, null, null)?.use { c: Cursor ->
            if (!c.moveToFirst()) return@use null
            val i = c.getColumnIndex(column)
            if (i < 0 || c.isNull(i)) null else c.getLong(i).takeIf { it > 0 }
        }
    } catch (_: Exception) {
        null
    }
}
