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
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import com.luminalabs.datestamp.stamp.Box
import com.luminalabs.datestamp.stamp.FrameGeometry
import com.luminalabs.datestamp.stamp.StampColors
import com.luminalabs.datestamp.stamp.StampEffect
import com.luminalabs.datestamp.stamp.StampFont
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampPlacement
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.StampText
import java.time.LocalDateTime
import java.util.Locale

/**
 * Draws a stamp onto a photo. One code path for the preview and the saved copy, so what
 * the style screen shows is what lands in Pictures.
 *
 * Glow copies how a date back exposes film: a light behind a segment mask burns a soft
 * halo into the emulsion around a hot, slightly paler core. That is three passes in
 * screen blend (it can only lighten, like light on film): a wide halo, a tight glow, and
 * the core. Ink effects (shadow, flat, outline, label) draw in normal blend inside a
 * layer, so opacity fades the whole stamp evenly.
 *
 * Needs a software canvas (BlurMaskFilter is ignored on hardware canvases), so callers
 * pass a mutable software bitmap when there is no frame.
 */
class StampRenderer(context: Context) {

    private val fonts = StampFonts.get(context)
    private val bounds = Rect()

    /**
     * Stamps [photo] and returns the result. With no frame this draws on [photo] itself
     * and returns it (no second full-size bitmap). A frame returns a new, larger bitmap;
     * [photo] is then left untouched for the caller to recycle.
     *
     * [hasTime] is false for a date typed by hand: the stamp then never shows a time.
     * [frameNumber] is printed on the negative frame's edge.
     */
    fun render(
        photo: Bitmap,
        settings: StampSettings,
        date: LocalDateTime,
        hasTime: Boolean,
        locale: Locale = Locale.getDefault(),
        frameNumber: Int = 1,
    ): Bitmap {
        val s = settings.normalized().drawn()
        val geometry = FrameGeometry.of(s.frame, photo.width, photo.height)
        val target: Bitmap
        val canvas: Canvas
        if (s.frame == StampFrame.NONE) {
            require(photo.isMutable) { "Stamping draws on the photo; decode it mutable." }
            target = photo
            canvas = Canvas(target)
        } else {
            target = Bitmap.createBitmap(geometry.canvasWidth, geometry.canvasHeight, Bitmap.Config.ARGB_8888)
            canvas = Canvas(target)
            drawFrame(canvas, s.frame, geometry, photo, frameNumber)
        }

        val text = StampText.of(s, date, hasTime, locale)
        if (text.isBlank()) return target

        var digit = StampPlacement.digitHeight(s, geometry.photo.width, geometry.photo.height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        fonts.apply(paint, s.font)
        paint.textSize = digit / fonts.digitRatio(s.font)
        var layout = layout(text, paint, digit, s.font)

        // A long date in a big size shrinks to fit between the margins.
        val maxWidth = StampPlacement.maxWidth(s, geometry)
        val needed = layout.width + 2 * padX(s.effect, digit)
        if (needed > maxWidth) {
            val scale = maxWidth / needed
            digit *= scale
            paint.textSize *= scale
            layout = layout(text, paint, digit, s.font)
        }

        val padX = padX(s.effect, digit)
        val padY = padY(s.effect, digit)
        val box = StampPlacement.place(geometry, s, layout.width + 2 * padX, layout.height + 2 * padY)
        val x = box.left + padX
        val baseline = box.top + padY - layout.top
        val color = s.color.toInt()

        when (s.effect) {
            StampEffect.GLOW -> drawLight(canvas, layout, paint, x, baseline, digit, color, s.opacity, bloom = false)
            StampEffect.BLOOM -> drawLight(canvas, layout, paint, x, baseline, digit, color, s.opacity, bloom = true)
            StampEffect.SOFT -> drawSoft(canvas, layout, paint, x, baseline, digit, color, s.opacity)
            else -> {
                val reach = digit * 0.6f
                val alpha = (s.opacity * 255).toInt().coerceIn(0, 255)
                val restore = if (alpha < 255) {
                    canvas.saveLayerAlpha(box.left - reach, box.top - reach, box.right + reach, box.bottom + reach, alpha)
                } else {
                    canvas.save()
                }
                when (s.effect) {
                    StampEffect.SHADOW -> drawShadow(canvas, layout, paint, x, baseline, digit, color)
                    StampEffect.OUTLINE -> drawOutline(canvas, layout, paint, x, baseline, digit, s.color)
                    StampEffect.LABEL -> drawLabel(canvas, layout, paint, x, baseline, digit, s.color, box.left, box.top, box.width, box.height)
                    else -> drawFlat(canvas, layout, paint, x, baseline, digit, color)
                }
                canvas.restoreToCount(restore)
            }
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

    private fun layout(text: String, paint: Paint, digit: Float, font: StampFont): Layout {
        val runs = ArrayList<Run>()
        val sb = StringBuilder()
        fun flush() {
            if (sb.isNotEmpty()) {
                val s = sb.toString()
                runs += Run.Text(s, paint.measureText(s))
                sb.clear()
            }
        }
        for (c in text) {
            if (font.segment && c == StampText.TICK) {
                flush()
                runs += Run.Tick(digit * TICK_ADVANCE)
            } else {
                sb.append(c)
            }
        }
        flush()
        // Segment fonts: measure a full cell ("8") so every date sits on the same box,
        // whatever digits it has. Other fonts: measure the actual text, descenders included.
        val probe = if (font.segment) "8" else text.ifEmpty { "0" }
        paint.getTextBounds(probe, 0, probe.length, bounds)
        return Layout(
            runs = runs,
            width = runs.sumOf { it.advance.toDouble() }.toFloat(),
            top = bounds.top.toFloat(),
            height = bounds.height().toFloat(),
        )
    }

    private fun drawRuns(canvas: Canvas, layout: Layout, paint: Paint, x: Float, baseline: Float, digit: Float) {
        var pen = x
        for (run in layout.runs) {
            when (run) {
                is Run.Text -> canvas.drawText(run.value, pen, baseline, paint)
                is Run.Tick -> canvas.drawPath(tickPath(pen, baseline + layout.top, digit), paint)
            }
            pen += run.advance
        }
    }

    /** The year tick: a short slanted bar at cap height, matching DSEG's italic slant. */
    private fun tickPath(x: Float, top: Float, digit: Float): Path {
        val w = digit * 0.09f
        val h = digit * 0.26f
        val slant = h * 0.22f
        val left = x + digit * 0.06f
        return Path().apply {
            moveTo(left + slant, top)
            lineTo(left + slant + w, top)
            lineTo(left + w, top + h)
            lineTo(left, top + h)
            close()
        }
    }

    private fun padX(effect: StampEffect, digit: Float) = if (effect == StampEffect.LABEL) digit * 0.45f else 0f

    private fun padY(effect: StampEffect, digit: Float) = if (effect == StampEffect.LABEL) digit * 0.32f else 0f

    // ---- Effects ------------------------------------------------------------------------

    private fun drawLight(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        digit: Float,
        color: Int,
        opacity: Float,
        bloom: Boolean,
    ) {
        paint.style = Paint.Style.FILL
        paint.blendMode = BlendMode.SCREEN
        if (bloom) {
            pass(canvas, layout, paint, x, baseline, digit, color, 0.35f * opacity, digit * 1.6f)
            pass(canvas, layout, paint, x, baseline, digit, color, 0.85f * opacity, digit * 0.9f)
        } else {
            pass(canvas, layout, paint, x, baseline, digit, color, 0.5f * opacity, digit * 0.45f)
        }
        pass(canvas, layout, paint, x, baseline, digit, color, 0.9f * opacity, digit * 0.12f)
        // The core runs hotter than the halo: tint toward white, like an overexposed centre.
        val core = ColorUtils.blendARGB(color, Color.WHITE, if (bloom) 0.45f else 0.3f)
        pass(canvas, layout, paint, x, baseline, digit, core, opacity, digit * 0.015f)
        paint.maskFilter = null
        paint.blendMode = null
    }

    /** Out of focus: a soft spread and a blurred core, in normal blend so dark colours work. */
    private fun drawSoft(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        digit: Float,
        color: Int,
        opacity: Float,
    ) {
        paint.style = Paint.Style.FILL
        pass(canvas, layout, paint, x, baseline, digit, color, 0.4f * opacity, digit * 0.3f)
        pass(canvas, layout, paint, x, baseline, digit, color, 0.92f * opacity, digit * 0.055f)
        paint.maskFilter = null
    }

    private fun pass(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        digit: Float,
        color: Int,
        alpha: Float,
        blur: Float,
    ) {
        paint.color = color
        paint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
        paint.maskFilter = if (blur >= 0.5f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null
        drawRuns(canvas, layout, paint, x, baseline, digit)
    }

    private fun drawFlat(canvas: Canvas, layout: Layout, paint: Paint, x: Float, baseline: Float, digit: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        drawRuns(canvas, layout, paint, x, baseline, digit)
    }

    private fun drawShadow(canvas: Canvas, layout: Layout, paint: Paint, x: Float, baseline: Float, digit: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        // Enough to lift white text off a white sky; too faint to read as a "shadow effect".
        paint.setShadowLayer(digit * 0.09f, 0f, digit * 0.03f, Color.argb(115, 0, 0, 0))
        drawRuns(canvas, layout, paint, x, baseline, digit)
        paint.clearShadowLayer()
    }

    private fun drawOutline(canvas: Canvas, layout: Layout, paint: Paint, x: Float, baseline: Float, digit: Float, color: Long) {
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = digit * 0.16f
        paint.color = contrast(color)
        drawRuns(canvas, layout, paint, x, baseline, digit)
        drawFlat(canvas, layout, paint, x, baseline, digit, color.toInt())
    }

    private fun drawLabel(
        canvas: Canvas,
        layout: Layout,
        paint: Paint,
        x: Float,
        baseline: Float,
        digit: Float,
        color: Long,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
    ) {
        val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = contrast(color)
            alpha = (0.88f * 255).toInt()
        }
        val r = digit * 0.18f
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), r, r, plate)
        drawFlat(canvas, layout, paint, x, baseline, digit, color.toInt())
    }

    /** A dark line or plate behind a light stamp, a light one behind a dark stamp. */
    private fun contrast(color: Long): Int =
        if (StampColors.luminance(color) > 0.3) FILM_BLACK else PAPER_CREAM

    // ---- Frames -------------------------------------------------------------------------

    private fun drawFrame(canvas: Canvas, frame: StampFrame, geometry: FrameGeometry, photo: Bitmap, frameNumber: Int) {
        when (frame) {
            StampFrame.PRINT -> canvas.drawColor(PRINT_WHITE)
            StampFrame.INSTANT -> canvas.drawColor(INSTANT_WHITE)
            StampFrame.NEGATIVE -> canvas.drawColor(FILM_BLACK)
            StampFrame.NONE -> Unit
        }
        canvas.drawBitmap(photo, geometry.photo.left, geometry.photo.top, Paint(Paint.FILTER_BITMAP_FLAG))
        if (frame == StampFrame.NEGATIVE) drawFilm(canvas, geometry, frameNumber)
    }

    /** Sprocket holes lit by the light table behind, and orange edge print like real film. */
    private fun drawFilm(canvas: Canvas, geometry: FrameGeometry, frameNumber: Int) {
        val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIGHT_TABLE }
        for (b in geometry.holes) {
            val r = minOf(b.width, b.height) * 0.2f
            canvas.drawRoundRect(RectF(b.left, b.top, b.right, b.bottom), r, r, hole)
        }
        val strips = geometry.edgeText
        if (strips.size < 2) return
        val thickness = if (geometry.filmHorizontal) strips[0].height else strips[0].width
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EDGE_PRINT
            textAlign = Paint.Align.CENTER
        }
        fonts.apply(ink, StampFont.LAB)
        ink.letterSpacing = 0.12f
        ink.textSize = thickness * 0.42f / fonts.digitRatio(StampFont.LAB)
        val n = frameNumber.coerceIn(0, 99)
        val first = listOf(0.25f to "$n", 0.75f to "${n}A")
        val second = listOf(0.3f to "SAFETY FILM", 0.8f to "400")
        drawEdge(canvas, geometry, strips[0], first, ink)
        drawEdge(canvas, geometry, strips[1], second, ink)
    }

    private fun drawEdge(
        canvas: Canvas,
        geometry: FrameGeometry,
        strip: Box,
        labels: List<Pair<Float, String>>,
        ink: Paint,
    ) {
        ink.getTextBounds("8", 0, 1, bounds)
        val half = bounds.height() / 2f
        for ((at, label) in labels) {
            if (geometry.filmHorizontal) {
                val cx = strip.left + strip.width * at
                val cy = strip.top + strip.height / 2f
                canvas.drawText(label, cx, cy + half, ink)
            } else {
                // Film runs top to bottom: the edge print reads along it, turned a quarter.
                val cx = strip.left + strip.width / 2f
                val cy = strip.top + strip.height * at
                canvas.save()
                canvas.rotate(90f, cx, cy)
                canvas.drawText(label, cx, cy + half, ink)
                canvas.restore()
            }
        }
    }

    private companion object {
        const val TICK_ADVANCE = 0.3f
        val PRINT_WHITE = Color.rgb(0xFB, 0xF8, 0xF2)
        val INSTANT_WHITE = Color.rgb(0xF4, 0xF1, 0xEA)
        val FILM_BLACK = Color.rgb(0x14, 0x12, 0x10)
        val PAPER_CREAM = Color.rgb(0xF6, 0xEF, 0xE3)
        val LIGHT_TABLE = Color.rgb(0xE9, 0xE2, 0xD2)
        val EDGE_PRINT = Color.argb(0xD9, 0xE5, 0x8A, 0x3A)
    }
}
