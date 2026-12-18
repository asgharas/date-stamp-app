package com.luminalabs.datestamp.settings

import android.content.Context
import androidx.core.content.edit
import com.luminalabs.datestamp.stamp.StampCorner
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.StampSize

/** The last look and options, so the next batch starts where the last one ended. */
class StampPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("stamp_settings", Context.MODE_PRIVATE)

    fun load(): StampSettings = StampSettings(
        look = StampLook.fromId(prefs.getString(LOOK, null)),
        order = StampOrder.fromId(prefs.getString(ORDER, null)),
        corner = StampCorner.fromId(prefs.getString(CORNER, null)),
        size = StampSize.fromId(prefs.getString(SIZE, null)),
        showTime = prefs.getBoolean(TIME, false),
        keepLocation = prefs.getBoolean(LOCATION, true),
    )

    fun save(s: StampSettings) = prefs.edit {
        putString(LOOK, s.look.id)
        putString(ORDER, s.order.id)
        putString(CORNER, s.corner.id)
        putString(SIZE, s.size.id)
        putBoolean(TIME, s.showTime)
        putBoolean(LOCATION, s.keepLocation)
    }

    private companion object {
        const val LOOK = "look"
        const val ORDER = "order"
        const val CORNER = "corner"
        const val SIZE = "size"
        const val TIME = "time"
        const val LOCATION = "location"
    }
}
