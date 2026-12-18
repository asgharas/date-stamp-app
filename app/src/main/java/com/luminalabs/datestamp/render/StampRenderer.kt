package com.luminalabs.datestamp.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import com.luminalabs.datestamp.stamp.Face
import com.luminalabs.datestamp.stamp.FrameGeometry
import com.luminalabs.datestamp.stamp.Glow
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampPlacement
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.StampText
import java.time.LocalDateTime
import java.util.Locale

/**
 * Draws a stamp onto a photo. One code path for the preview and the saved copy, so what
 * the style screen shows is what lands in Pictures.
 *
 * LED looks copy how a date back exposes film: a light behind a segment mask burns a
 * soft halo into the emulsion around a hot, slightly paler core. That is three passes in
 * screen blend (it can only lighten, like light on film): a wide halo, a tight glow, and
 * the core. Ink looks (typed, caption) are a flat fill with a faint drop shadow so they
 * read on any background; the lab-print look sets the date in the print's white foot.
 *
 * Needs a software canvas (BlurMaskFilter is ignored on hardware canvases), so callers
 * pass a mutable software bitmap.
 */
class StampRenderer(context: Context) {

    private val fonts = StampFonts.get(context)
    private val bounds = Rect()

    /**
     * Stamps [photo] and returns the result. For looks without a frame this draws on
     * [photo] itself and returns it (no second full-size bitmap). The lab-print look
     * returns a new, larger bitmap; [photo] is then left untouched for the caller to recycle.
     */
    fun render(
        photo: Bitmap,
        settings: StampSettings,
        date: LocalDateTime,
        showTime: Boolean,
        locale: Locale = Locale.getDefault(),
    ): Bitmap {
        val look = settings.look
        val geometry = FrameGeometry.of(look, photo.width, photo.height)
        val target: Bitmap
        val canvas: Canvas
        if (look.frame) {
            target = Bitmap.createBitmap(geometry.canvasWidth, geometry.canvasHeight, Bitmap.Config.ARGB_8888)
            canvas = Canvas(target)
            canvas.drawColor(PRINT_WHITE)
            canvas.drawBitmap(photo, geometry.photo.left, geometry.photo.top, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            require(photo.isMutable) { "Stamping draws on the photo; decode it mutable." }
            target = photo
            canvas = Canvas(target)
        }

        val text = StampText.of(look, settings.order, showTime, date, locale)
        val size = StampPlacement.textSize(settings, geometry.photo.width, geometry.photo.height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = fonts.of(look.face)
            textSize = size
            letterSpacing = if (look.face == Face.MONO) 0.06f else 0.02f
        }
        val layout = layout(text, paint, size, look.face)
        val box = StampPlacement.place(geometry, settings.corner, look.frame, layout.width, layout.height)
        val baseline = box.top - layout.top

        when (look.glow) {
            Glow.LED -> drawLed(canvas, layout, paint, box.left, baseline, look, size, bloom = false)
            Glow.BLOOM -> drawLed(canvas, layout, paint, box.left, baseline, look, size, bloom = true)
            Glow.INK -> drawInk(canvas, layout, paint, box.left, baseline, look, size)
        }
        return target
    }

    // ---- Layout -------------------------------------------------------------------------

    /** A stamp line split into runs: plain text, or the year tick that DSEG lacks. */
    private class Layout(val runs: List<Run>, val width: Float, val top: Float, val height: Float)

    private sealed interface Run {
        val advance: Float
        class Text(val value: String, override val advance: Float) : Run
        class Tick(override val advance: Float) : Run
    }

    private fun layout(text: String, paint: Paint, size: Float, face: Face): Layout {
        val runs = ArrayList<Run>()
        val segment = face == Face.SEGMENT7 || face == Face.SEGMENT14
        val sb = StringBuilder()
        fun flush() {
            if (sb.isNotEmpty()) {
                val s = sb.toString()
                runs += Run.Text(s, paint.measureText(s))
                sb.clear()
            }
        }
        for (c in text) {
            if (segment && c == StampText.TICK) {
                flush()
                runs += Run.Tick(size * TICK_ADVANCE)
            } else {
                sb.append(c)
            }
        }
        flush()
        val plain = text.replace(StampText.TICK.toString(), "")
        // Segment faces: measure a full cell ("8") so every date sits on the same box,
        // whatever digits it has. Other faces: measure the actual text.
        val probe = if (segment) "8" else plain.ifEmpty { "0" }
        paint.getTextBounds(probe, 0, probe.length, bounds)
        return Layout(
            runs = runs,
            width = runs.sumOf { it.advance.toDouble() }.toFloat(),
            top = bounds.top.toFloat(),
            height = bounds.height().toFloat(),
        )
    }

    private fun drawRuns(canvas: Canvas, layout: Layout, paint: Paint, x: Float, baseline: Float, size: Float) {
        var pen = x
        for (run in layout.runs) {
            when (run) {
                is Run.Text -> canvas.drawText(run.value, pen, baseline, paint)
                is Run.Tick -> canvas.drawPath(tickPath(pen, baseline + layout.top, size), paint)
            }
            pen += run.advance
        }
    }

    /** The year tick: a short slanted bar at cap height, matching DSEG's italic slant. */
    private fun tickPath(x: Float, top: Float, size: Float): Path {
        val w = size * 0.09f
        val h = size * 0.26f
        val slant = h * 0.22f
        val left = x + size * 0.06f
        return Path().apply {
            moveTo(left + slant, top)
            lineTo(left + slant + w, top)
            lineTo(left + w, top + h)
            lineTo(left, top + h)
            close()
        }
    }

    // ---- Looks --------------------------------------------------------------------------

    private fun drawLed(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        look: StampLook,
        size: Float,
        bloom: Boolean,
    ) {
        val color = look.color.toInt()
        paint.style = Paint.Style.FILL
        paint.blendMode = BlendMode.SCREEN
        if (bloom) {
            pass(canvas, layout, paint, x, baseline, size, color, alpha = 0.35f, blur = size * 1.6f)
            pass(canvas, layout, paint, x, baseline, size, color, alpha = 0.85f, blur = size * 0.9f)
        } else {
            pass(canvas, layout, paint, x, baseline, size, color, alpha = 0.5f, blur = size * 0.45f)
        }
        pass(canvas, layout, paint, x, baseline, size, color, alpha = 0.9f, blur = size * 0.12f)
        // The core runs hotter than the halo: tint toward white, like an overexposed centre.
        val core = ColorUtils.blendARGB(color, Color.WHITE, if (bloom) 0.45f else 0.3f)
        pass(canvas, layout, paint, x, baseline, size, core, alpha = 1f, blur = size * 0.015f)
        paint.maskFilter = null
        paint.blendMode = null
    }

    private fun pass(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        size: Float,
        color: Int,
        alpha: Float,
        blur: Float,
    ) {
        paint.color = color
        paint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
        paint.maskFilter = if (blur >= 0.5f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        drawRuns(canvas, layout, paint, x, baseline, size)
    }

    private fun drawInk(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        look: StampLook,
        size: Float,
    ) {
        paint.style = Paint.Style.FILL
        paint.color = look.color.toInt()
        if (!look.frame) {
            // Enough to lift white text off a white sky; too faint to read as a "shadow effect".
            paint.setShadowLayer(size * 0.09f, 0f, size * 0.03f, Color.argb(115, 0, 0, 0))
        }
        drawRuns(canvas, layout, paint, x, baseline, size)
        paint.clearShadowLayer()
    }

    private companion object {
        const val TICK_ADVANCE = 0.3f
        val PRINT_WHITE = Color.rgb(0xFB, 0xF8, 0xF2)
    }
}
