package com.luminalabs.datestamp.batch

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import com.luminalabs.datestamp.stamp.StampSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one batch that can run at a time, shared by the screens and [StampService].
 * The service does the work; the screens only watch [state]. Lives as long as the
 * process, which the foreground service keeps alive while a batch runs.
 */
object StampJob {

    sealed interface State {
        data object Idle : State

        data class Running(
            val done: Int,
            val total: Int,
            val current: Uri?,
            val stopping: Boolean = false,
        ) : State

        data class Finished(
            val saved: List<Uri>,
            val failed: Int,
            /** Photos left out before the batch started (no date, can't open). */
            val skipped: Int,
            val stopped: Boolean,
            /** The settings the batch used, so the done screen can show each stamp in full. */
            val settings: StampSettings = StampSettings(),
        ) : State
    }

    internal class Pending(val items: List<StampItem>, val settings: StampSettings, val skipped: Int)

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile internal var pending: Pending? = null
        private set

    /** True while an app screen is on screen; the service then skips the "done" notification. */
    @Volatile var uiVisible: Boolean = false

    fun start(context: Context, items: List<StampItem>, settings: StampSettings, skipped: Int) {
        if (_state.value is State.Running || items.isEmpty()) return
        pending = Pending(items, settings, skipped)
        _state.value = State.Running(done = 0, total = items.size, current = items.first().uri)
        ContextCompat.startForegroundService(context, Intent(context, StampService::class.java))
    }

    fun stop(context: Context) {
        val s = _state.value as? State.Running ?: return
        _state.value = s.copy(stopping = true)
        context.startService(Intent(context, StampService::class.java).setAction(StampService.ACTION_STOP))
    }

    /** Back to the light table: forget the finished batch. */
    fun acknowledge() {
        if (_state.value is State.Finished) _state.value = State.Idle
    }

    internal fun take(): Pending? = pending.also { pending = null }

    internal fun report(state: State) {
        _state.value = state
    }
}
