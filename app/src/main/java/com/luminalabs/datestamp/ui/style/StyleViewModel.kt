package com.luminalabs.datestamp.ui.style

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.render.StampRenderer
import com.luminalabs.datestamp.settings.StampPrefs
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.pick.DateState
import com.luminalabs.datestamp.ui.pick.PickedPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.max

/**
 * Settings for the batch and the live preview. The preview runs the real renderer on a
 * ~1600 px copy of the photo, so it matches the saved file (only the pixel count differs;
 * text size and glow scale with the photo).
 */
class StyleViewModel(
    application: Application,
    private val saved: SavedStateHandle,
) : AndroidViewModel(application) {

    private val prefs = StampPrefs(application)
    private val resolver = application.contentResolver
    private val renderer by lazy { StampRenderer(application) }

    private val _settings = MutableStateFlow(prefs.load())
    val settings: StateFlow<StampSettings> = _settings.asStateFlow()

    /** One date for every photo with none. Null = leave those photos out. */
    private val _manualDate = MutableStateFlow(saved.get<Long>(KEY_MANUAL)?.let(LocalDate::ofEpochDay))
    val manualDate: StateFlow<LocalDate?> = _manualDate.asStateFlow()

    /** Applies a change, fixes parts that no longer fit together, and saves it. */
    fun update(transform: (StampSettings) -> StampSettings) {
        _settings.update { transform(it).normalized() }
        prefs.save(_settings.value)
    }

    fun setManualDate(date: LocalDate?) {
        _manualDate.value = date
        saved[KEY_MANUAL] = date?.toEpochDay()
    }

    // ---- Preview ------------------------------------------------------------------------

    /** Decoded preview bases, ~7 MB each. Four covers the visible page and its neighbours. */
    private val bases = object : LruCache<Uri, Bitmap>(4) {}
    private val decodeLock = Mutex()

    /**
     * The preview of [uri] stamped with [date], or the plain photo when [date] is null
     * (a no-date photo being left out). Null if the photo can't be opened. [frameNumber]
     * is printed on the negative frame's edge, as in the saved copy.
     */
    suspend fun preview(
        uri: Uri,
        date: LocalDateTime?,
        hasTime: Boolean,
        settings: StampSettings,
        frameNumber: Int,
    ): Bitmap? =
        withContext(Dispatchers.Default) {
            val base = decodeLock.withLock { bases.get(uri) ?: decode(uri)?.also { bases.put(uri, it) } }
                ?: return@withContext null
            val copy = base.copy(Bitmap.Config.ARGB_8888, true) ?: return@withContext null
            if (date == null) return@withContext copy
            val out = renderer.render(copy, settings, date, hasTime = hasTime, frameNumber = frameNumber)
            if (out !== copy) copy.recycle()
            out
        }

    private suspend fun decode(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val long = max(w, h)
                if (long > PREVIEW_LONG_SIDE) {
                    val scale = PREVIEW_LONG_SIDE.toFloat() / long
                    decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                }
            }
        }.getOrNull()
    }

    override fun onCleared() {
        bases.evictAll()
    }

    // ---- Batch --------------------------------------------------------------------------

    /** The photos that will be stamped, in contact-sheet order, with their final dates. */
    fun itemsFor(photos: List<PickedPhoto>): List<StampItem> {
        val manual = _manualDate.value
        val zone = ZoneId.systemDefault()
        return photos.mapNotNull { photo ->
            when (val d = photo.date) {
                is DateState.Found -> StampItem(
                    uri = photo.uri,
                    date = d.date.local,
                    hasTime = true,
                    takenEpochMillis = (d.date.offset?.let { d.date.local.toInstant(it) }
                        ?: d.date.local.atZone(zone).toInstant()).toEpochMilli(),
                )
                DateState.Missing -> manual?.let {
                    val noon = it.atTime(12, 0)
                    StampItem(photo.uri, noon, hasTime = false, takenEpochMillis = noon.atZone(zone).toInstant().toEpochMilli())
                }
                DateState.Reading, DateState.Unreadable -> null
            }
        }
    }

    private companion object {
        const val KEY_MANUAL = "manual_date"
        const val PREVIEW_LONG_SIDE = 1600
    }
}
