package com.luminalabs.datestamp.ui.components

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** One set of curves for the whole app (from the design-engineering motion rules). */
object Motion {
    /** Entrances, presses, anything responding to the user: fast start. */
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** Things moving across the screen (screen changes, the preview pager, sliding keys). */
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    /** Sheets sliding up. */
    val Drawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PRESS = 120
    const val SMALL = 180
    const val SCREEN = 280
}

/**
 * True when the user turned animations off in the system (Remove animations, or the
 * animator scale at 0). Parts that move then snap; colour and opacity changes stay.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
