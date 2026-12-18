package com.luminalabs.datestamp.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import com.luminalabs.datestamp.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The detent click of the knobs and switches: a short tick sound plus a haptic tick.
 *
 * - The sound plays only with the ringer on normal, so silent and vibrate mode mute it,
 *   and only while the user's Click switch is on.
 * - The haptic tick goes through the view, so it follows the phone's own touch
 *   feedback setting.
 * - Fast spins are thinned to one click per [MIN_GAP_MS], so a quick turn sounds like a
 *   ratchet, not a buzz.
 */
object Clicker {
    private const val PREFS = "app"
    private const val KEY = "click_sound"
    private const val MIN_GAP_MS = 28L
    private const val VOLUME = 0.45f

    private var pool: SoundPool? = null
    private var soundId = 0
    private var loaded = false
    private var audio: AudioManager? = null
    private var lastPlay = 0L

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        _enabled.value = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)
        audio = app.getSystemService(AudioManager::class.java)
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build().also { p ->
            p.setOnLoadCompleteListener { _, id, status -> if (id == soundId && status == 0) loaded = true }
            soundId = p.load(app, R.raw.knob_click, 1)
        }
    }

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit { putBoolean(KEY, on) }
    }

    /** The sound alone. Callers in Compose use [rememberDetent], which adds the haptic tick. */
    fun play() {
        if (!_enabled.value || !loaded) return
        if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPlay < MIN_GAP_MS) return
        lastPlay = now
        pool?.play(soundId, VOLUME, VOLUME, 1, 0, 1f)
    }
}

/**
 * One detent: haptic tick plus click. For knob steps, switch flips and the d-pad.
 * Buttons that start work use a stronger confirm haptic instead (see [rememberConfirm]).
 */
@Composable
fun rememberDetent(): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            Clicker.play()
        }
    }
}

/** A firmer tap for the main buttons (Stamp, Share), with no sound. */
@Composable
fun rememberConfirm(): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
    }
}
