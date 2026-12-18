package com.luminalabs.datestamp.render

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.stamp.Face

/**
 * Typefaces for drawing stamps on bitmaps. Loaded once per process; the same faces draw
 * the live preview and the saved copy, so the preview is exactly what gets saved.
 */
class StampFonts private constructor(
    private val segment7: Typeface,
    private val segment14: Typeface,
    private val mono: Typeface,
    private val serif: Typeface,
) {
    fun of(face: Face): Typeface = when (face) {
        Face.SEGMENT7 -> segment7
        Face.SEGMENT14 -> segment14
        Face.MONO -> mono
        Face.SERIF -> serif
    }

    companion object {
        @Volatile private var instance: StampFonts? = null

        fun get(context: Context): StampFonts = instance ?: synchronized(this) {
            instance ?: load(context.applicationContext).also { instance = it }
        }

        private fun load(c: Context): StampFonts {
            fun font(id: Int) = ResourcesCompat.getFont(c, id) ?: Typeface.DEFAULT
            return StampFonts(
                segment7 = font(R.font.dseg7_classic_bold_italic),
                segment14 = font(R.font.dseg14_classic_bold_italic),
                mono = font(R.font.plex_mono_medium),
                serif = font(R.font.instrument_serif_italic),
            )
        }
    }
}
