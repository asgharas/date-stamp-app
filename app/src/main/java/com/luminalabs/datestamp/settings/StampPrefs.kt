package com.luminalabs.datestamp.settings

import android.content.Context
import androidx.core.content.edit
import com.luminalabs.datestamp.stamp.DateStyle
import com.luminalabs.datestamp.stamp.StampEffect
import com.luminalabs.datestamp.stamp.StampFont
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampPosition
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.TimeMode

/**
 * The last stamp settings, so the next batch starts where the last one ended.
 *
 * The first version saved a look id, a corner and a size letter (s/m/l). Those still load:
 * the look fills in the parts it sets, the corner ids are the same as the new positions,
 * and the size letters map to the same digit heights as before.
 */
class StampPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("stamp_settings", Context.MODE_PRIVATE)

    fun load(): StampSettings {
        val base = StampLook.fromId(prefs.getString(LOOK, null))?.let { StampSettings().withLook(it) } ?: StampSettings()
        val oldTime = prefs.getBoolean(OLD_TIME, false)
        return StampSettings(
            font = StampFont.fromId(prefs.getString(FONT, null)) ?: base.font,
            color = if (prefs.contains(COLOR)) prefs.getLong(COLOR, base.color) else base.color,
            effect = StampEffect.fromId(prefs.getString(EFFECT, null)) ?: base.effect,
            style = DateStyle.fromId(prefs.getString(STYLE, null)) ?: base.style,
            order = StampOrder.fromId(prefs.getString(ORDER, null)),
            time = TimeMode.fromId(prefs.getString(TIME_MODE, null)) ?: if (oldTime) TimeMode.WITH_DATE else TimeMode.OFF,
            hour12 = prefs.getBoolean(HOUR12, false),
            position = StampPosition.fromId(prefs.getString(POSITION, null) ?: prefs.getString(OLD_CORNER, null)),
            size = if (prefs.contains(SIZE_F)) prefs.getFloat(SIZE_F, StampSettings.DEFAULT_SIZE) else oldSize(prefs.getString(OLD_SIZE, null)),
            margin = prefs.getFloat(MARGIN, StampSettings.DEFAULT_MARGIN),
            opacity = prefs.getFloat(OPACITY, 1f),
            frame = StampFrame.fromId(prefs.getString(FRAME, null)) ?: base.frame,
            keepLocation = prefs.getBoolean(LOCATION, true),
        ).normalized()
    }

    fun save(s: StampSettings) = prefs.edit {
        putString(FONT, s.font.id)
        putLong(COLOR, s.color)
        putString(EFFECT, s.effect.id)
        putString(STYLE, s.style.id)
        putString(ORDER, s.order.id)
        putString(TIME_MODE, s.time.id)
        putBoolean(HOUR12, s.hour12)
        putString(POSITION, s.position.id)
        putFloat(SIZE_F, s.size)
        putFloat(MARGIN, s.margin)
        putFloat(OPACITY, s.opacity)
        putString(FRAME, s.frame.id)
        putBoolean(LOCATION, s.keepLocation)
        remove(LOOK)
        remove(OLD_CORNER)
        remove(OLD_SIZE)
        remove(OLD_TIME)
    }

    private fun oldSize(id: String?): Float = when (id) {
        "s" -> 0.034f
        "l" -> 0.066f
        else -> StampSettings.DEFAULT_SIZE
    }

    private companion object {
        const val FONT = "font"
        const val COLOR = "color"
        const val EFFECT = "effect"
        const val STYLE = "style"
        const val ORDER = "order"
        const val TIME_MODE = "time_mode"
        const val HOUR12 = "hour12"
        const val POSITION = "position"
        const val SIZE_F = "size_f"
        const val MARGIN = "margin"
        const val OPACITY = "opacity"
        const val FRAME = "frame"
        const val LOCATION = "location"

        // Keys from the first version, read once and then removed.
        const val LOOK = "look"
        const val OLD_CORNER = "corner"
        const val OLD_SIZE = "size"
        const val OLD_TIME = "time"
    }
}
