package com.luminalabs.datestamp.batch

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.luminalabs.datestamp.render.StampRenderer
import com.luminalabs.datestamp.stamp.DecodeBudget
import com.luminalabs.datestamp.stamp.OutputName
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampSettings
import java.io.File
import java.io.FileOutputStream

/**
 * Stamps one photo into a new JPEG in Pictures/Date Stamp. The original is only read.
 *
 * Steps: decode at full resolution (ImageDecoder applies the EXIF rotation, so the copy
 * is upright and its orientation tag is reset), draw the stamp, encode JPEG at quality 95,
 * copy the camera data across, then publish through MediaStore with IS_PENDING so the
 * gallery never shows a half-written file.
 */
class StampProcessor(private val context: Context) {

    private val resolver: ContentResolver = context.contentResolver
    private val renderer = StampRenderer(context)

    sealed interface Result {
        data class Saved(val uri: Uri) : Result
        data class Failed(val reason: Throwable) : Result
    }

    fun process(item: StampItem, settings: StampSettings, index: Int): Result {
        val temp = File(context.cacheDir, "stamp_$index.jpg")
        return try {
            val stamped = decodeAndStamp(item, settings, index)
            try {
                FileOutputStream(temp).use { out ->
                    check(stamped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) { "JPEG encode failed" }
                }
                copyExif(item.uri, temp, stamped.width, stamped.height, settings.keepLocation)
            } finally {
                stamped.recycle()
            }
            Result.Saved(publish(temp, OutputName.of(displayName(item.uri), index, item.date, item.hasTime), item.takenEpochMillis))
        } catch (t: Throwable) {
            // OutOfMemoryError included: one oversized photo must not end the batch.
            Result.Failed(t)
        } finally {
            temp.delete()
        }
    }

    private fun decodeAndStamp(item: StampItem, settings: StampSettings, index: Int): Bitmap {
        // Full resolution when it fits. A frame holds two bitmaps at once (photo and
        // framed copy), so it gets a smaller share per bitmap.
        val framed = settings.frame != StampFrame.NONE
        val share = if (framed) FRAMED_SHARE else PLAIN_SHARE
        val budget = (Runtime.getRuntime().maxMemory() * share).toLong()
        val photo = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, item.uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = !framed
            val (w, h) = DecodeBudget.targetSize(info.size.width, info.size.height, budget)
            if (w != info.size.width || h != info.size.height) decoder.setTargetSize(w, h)
        }
        val out = renderer.render(photo, settings, item.date, hasTime = item.hasTime, frameNumber = index + 1)
        if (out !== photo) photo.recycle()
        return out
    }

    /**
     * Carries the camera's data to the copy: dates, camera and lens, exposure. Pixel size
     * and orientation are set for the new image. Location is copied only when the user
     * keeps it and the photo shared it with this app.
     */
    private fun copyExif(source: Uri, target: File, width: Int, height: Int, keepLocation: Boolean) {
        val src = runCatching { resolver.openInputStream(source)?.use { ExifInterface(it) } }.getOrNull()
        val dst = ExifInterface(target)
        if (src != null) {
            val tags = if (keepLocation) BASE_TAGS + GPS_TAGS else BASE_TAGS
            for (tag in tags) src.getAttribute(tag)?.let { dst.setAttribute(tag, it) }
        }
        dst.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        dst.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
        dst.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
        dst.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
        dst.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
        dst.saveAttributes()
    }

    private fun publish(file: File, name: String, takenMillis: Long): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
            put(MediaStore.Images.Media.DATE_TAKEN, takenMillis)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: error("MediaStore refused the new photo")
        try {
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                ?: error("Could not open the new photo for writing")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
        return uri
    }

    private fun displayName(uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    companion object {
        const val FOLDER = "Date Stamp"
        const val JPEG_QUALITY = 95

        /** Share of the heap one decoded photo may use (largeHeap on): ~44 MP on a 512 MB heap. */
        private const val PLAIN_SHARE = 0.3f
        private const val FRAMED_SHARE = 0.17f

        private val BASE_TAGS = listOf(
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_OFFSET_TIME,
            ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
            ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
            ExifInterface.TAG_SUBSEC_TIME,
            ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
            ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_LENS_MAKE,
            ExifInterface.TAG_LENS_MODEL,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
            ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
            ExifInterface.TAG_EXPOSURE_PROGRAM,
            ExifInterface.TAG_METERING_MODE,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_COPYRIGHT,
        )

        private val GPS_TAGS = listOf(
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_IMG_DIRECTION,
            ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        )

    }
}
