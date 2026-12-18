package com.luminalabs.datestamp.render

import android.content.Context
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.stamp.StampFont
import java.util.concurrent.ConcurrentHashMap

/** The bundled font file for each stamp font. The UI uses the same files for its samples. */
@FontRes
fun fontResOf(font: StampFont): Int = when (font) {
    StampFont.LCD -> R.font.dseg7_classic_bold_italic
    StampFont.LCD_ROUND -> R.font.dseg7_modern_bold_italic
    StampFont.LCD_UPRIGHT -> R.font.dseg7_classic_bold
    StampFont.ALPHA -> R.font.dseg14_classic_bold_italic
    StampFont.DIGICAM -> R.font.stamp_vt323
    StampFont.DOTS -> R.font.stamp_dotgothic16
    StampFont.PIXEL -> R.font.stamp_silkscreen
    StampFont.DIGITAL -> R.font.stamp_orbitron
    StampFont.LAB -> R.font.plex_mono_medium
    StampFont.TYPEWRITER -> R.font.stamp_courier_prime_bold
    StampFont.WORN -> R.font.stamp_special_elite
    StampFont.SPACE -> R.font.stamp_space_mono_bold
    StampFont.CAPTION -> R.font.instrument_serif_italic
    StampFont.POSTER -> R.font.stamp_bebas_neue
    StampFont.HAND -> R.font.stamp_caveat
    StampFont.MARKER -> R.font.stamp_permanent_marker
    StampFont.SCRIPT -> R.font.stamp_homemade_apple
}

/**
 * Typefaces for drawing stamps on bitmaps, loaded on first use and kept for the process.
 * The same faces draw the live preview and the saved copy, so the preview is exactly what
 * gets saved.
 *
 * Fonts draw digits at very different heights for the same text size (DSEG fills the em,
 * VT323 uses about half of it). [digitRatio] measures each font's "8", so the size slider
 * means the same digit height whatever the font.
 */
class StampFonts private constructor(private val context: Context) {

    private val faces = ConcurrentHashMap<StampFont, Typeface>()
    private val ratios = ConcurrentHashMap<StampFont, Float>()

    fun of(font: StampFont): Typeface = faces.getOrPut(font) {
        ResourcesCompat.getFont(context, fontResOf(font)) ?: Typeface.DEFAULT
    }

    /** Applies [font] to [paint]: face, the variable-font weight, and letter spacing. */
    fun apply(paint: Paint, font: StampFont) {
        paint.typeface = of(font)
        paint.setFontVariationSettings(if (font.weight != 400) "'wght' ${font.weight}" else null)
        paint.letterSpacing = font.tracking
    }

    /** Height of the digit "8" as a share of the text size. */
    fun digitRatio(font: StampFont): Float = ratios.getOrPut(font) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        apply(paint, font)
        paint.textSize = PROBE_SIZE
        val bounds = Rect()
        paint.getTextBounds("8", 0, 1, bounds)
        (bounds.height() / PROBE_SIZE).takeIf { it > 0.2f } ?: 0.7f
    }

    companion object {
        private const val PROBE_SIZE = 400f

        @Volatile private var instance: StampFonts? = null

        fun get(context: Context): StampFonts = instance ?: synchronized(this) {
            instance ?: StampFonts(context.applicationContext).also { instance = it }
        }
    }
}
