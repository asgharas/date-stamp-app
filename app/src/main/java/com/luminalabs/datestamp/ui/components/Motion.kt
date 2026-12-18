package com.luminalabs.datestamp.ui.components

import androidx.compose.animation.core.CubicBezierEasing

/** One set of curves for the whole app (from the design-engineering motion rules). */
object Motion {
    /** Entrances, presses, anything responding to the user: fast start. */
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** Things moving across the screen (screen changes, the preview pager). */
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    /** Sheets and the camera back sliding up. */
    val Drawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PRESS = 120
    const val SMALL = 180
    const val SCREEN = 280
}
