package com.luminalabs.datestamp.ui.pick

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.luminalabs.datestamp.data.PhotoDateReader
import com.luminalabs.datestamp.data.Selection
import com.luminalabs.datestamp.data.TakenDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

sealed interface DateState {
    data object Reading : DateState
    data class Found(val date: TakenDate) : DateState
    data object Missing : DateState
    /** The photo can no longer be opened (deleted from the gallery, or access ended). */
    data object Unreadable : DateState
}

data class PickedPhoto(val key: String, val uri: Uri, val date: DateState)

data class PickUiState(val photos: List<PickedPhoto> = emptyList()) {
    val count: Int get() = photos.size
    val isFull: Boolean get() = photos.size >= Selection.MAX_PHOTOS
    val remaining: Int get() = Selection.remaining(photos.size)
    val readingCount: Int get() = photos.count { it.date is DateState.Reading }
    val estimatedCount: Int
        get() = photos.count { (it.date as? DateState.Found)?.date?.source?.isEstimate == true }
    val missingCount: Int get() = photos.count { it.date is DateState.Missing }
    val unreadableCount: Int get() = photos.count { it.date is DateState.Unreadable }
}

sealed interface PickEvent {
    data class Added(val added: Int, val duplicates: Int, val overLimit: Int) : PickEvent
    data object BatchFull : PickEvent
    data class Removed(val photo: PickedPhoto, val index: Int) : PickEvent
    data class SkippedNonImages(val count: Int) : PickEvent
}

/**
 * Holds the batch. The list of URIs survives process death through [SavedStateHandle];
 * dates are re-read on restore, which is cheap (EXIF headers only).
 */
class PickViewModel(
    application: Application,
    private val saved: SavedStateHandle,
) : AndroidViewModel(application) {

    private val resolver = application.contentResolver
    private val reader = PhotoDateReader(resolver)

    /** EXIF reads are I/O-bound; 4 at once keeps 100 photos fast without thrashing storage. */
    private val readPermits = Semaphore(4)

    private val dateCache = HashMap<String, DateState>()

    private val _state = MutableStateFlow(PickUiState())
    val state: StateFlow<PickUiState> = _state.asStateFlow()

    private val _events = Channel<PickEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        val restored = saved.get<ArrayList<String>>(KEY_PHOTOS).orEmpty()
        if (restored.isNotEmpty()) {
            _state.value = PickUiState(restored.map { PickedPhoto(it, Uri.parse(it), DateState.Reading) })
            restored.forEach(::readDate)
        }
    }

    /**
     * Photos from the system photo picker: already images, no type check needed.
     * Access is made persistable so the batch still opens if Android stops the app
     * mid-batch (stamping 100 full-size photos takes a while). Released on remove/clear.
     */
    fun addFromPicker(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            uris.forEach(::persistAccess)
            withContext(Dispatchers.Main) { addKeys(uris.map(Uri::toString)) }
        }
    }

    private fun persistAccess(uri: Uri) {
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Older pickers and share targets don't offer persistable access; the grant
            // then lasts while the app runs, which covers a normal session.
        }
    }

    private fun releaseAccess(keys: Collection<String>) {
        if (keys.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val held = resolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
            keys.filter { it in held }.forEach { key ->
                runCatching {
                    resolver.releasePersistableUriPermission(Uri.parse(key), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
    }

    /** Photos shared from another app: may include non-images, so check each type. */
    fun addFromShare(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val (images, others) = withContext(Dispatchers.IO) {
                uris.partition { uri ->
                    val type = runCatching { resolver.getType(uri) }.getOrNull()
                    // Some providers return no type; let the EXIF/decoder step decide later.
                    type == null || type.startsWith("image/")
                }
            }
            if (others.isNotEmpty()) _events.trySend(PickEvent.SkippedNonImages(others.size))
            addKeys(images.map(Uri::toString))
        }
    }

    private fun addKeys(keys: List<String>) {
        if (keys.isEmpty()) return
        val current = _state.value.photos.map { it.key }
        if (current.size >= Selection.MAX_PHOTOS) {
            _events.trySend(PickEvent.BatchFull)
            return
        }
        val outcome = Selection.add(current, keys)
        val byKey = _state.value.photos.associateBy { it.key }
        val photos = outcome.selection.map { key ->
            byKey[key] ?: PickedPhoto(key, Uri.parse(key), dateCache[key] ?: DateState.Reading)
        }
        commit(photos)
        photos.filter { it.date is DateState.Reading && it.key !in byKey }.forEach { readDate(it.key) }
        _events.trySend(PickEvent.Added(outcome.added, outcome.duplicates, outcome.overLimit))
    }

    fun remove(key: String) {
        val photos = _state.value.photos
        val index = photos.indexOfFirst { it.key == key }
        if (index < 0) return
        val removed = photos[index]
        commit(photos.toMutableList().apply { removeAt(index) })
        _events.trySend(PickEvent.Removed(removed, index))
    }

    /** Called when the undo snackbar is gone: the removal is final, so access is released. */
    fun finalizeRemove(photo: PickedPhoto) {
        if (_state.value.photos.none { it.key == photo.key }) releaseAccess(listOf(photo.key))
    }

    fun undoRemove(photo: PickedPhoto, index: Int) {
        val photos = _state.value.photos
        if (photos.any { it.key == photo.key } || photos.size >= Selection.MAX_PHOTOS) return
        val restored = photo.copy(date = dateCache[photo.key] ?: photo.date)
        commit(photos.toMutableList().apply { add(index.coerceIn(0, size), restored) })
    }

    fun clear() {
        val keys = _state.value.photos.map { it.key }
        commit(emptyList())
        releaseAccess(keys)
    }

    private fun commit(photos: List<PickedPhoto>) {
        _state.value = PickUiState(photos)
        saved[KEY_PHOTOS] = ArrayList(photos.map { it.key })
    }

    private fun readDate(key: String) {
        viewModelScope.launch {
            val result = readPermits.withPermit {
                when (val r = reader.read(Uri.parse(key))) {
                    is PhotoDateReader.Result.Found -> DateState.Found(r.date)
                    PhotoDateReader.Result.NoDate -> DateState.Missing
                    PhotoDateReader.Result.Unreadable -> DateState.Unreadable
                }
            }
            dateCache[key] = result
            _state.update { s ->
                PickUiState(s.photos.map { if (it.key == key) it.copy(date = result) else it })
            }
        }
    }

    private companion object {
        const val KEY_PHOTOS = "photos"
    }
}
