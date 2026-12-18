package com.luminalabs.datestamp.stamp

import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A rectangle in pixels. Pure so layout maths can be unit-tested off-device. */
data class Box(val left: Float, val top: Float, val width: Float, val height: Float) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

/**
 * Where the photo sits on the output canvas. With no frame the canvas is the photo.
 * Paper frames (print, instant) add a border, wider at the foot, and the date goes in
 * that [foot]. The negative frame adds black film with sprocket [holes] along the photo's
 * long sides and strips of [edgeText] between the holes and the film's edge, like the
 * frame numbers printed on real 35 mm film.
 */
data class FrameGeometry(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val photo: Box,
    val foot: Box? = null,
    val holes: List<Box> = emptyList(),
    val edgeText: List<Box> = emptyList(),
    /** True when the film runs left to right (a landscape photo); false when it runs top to bottom. */
    val filmHorizontal: Boolean = true,
) {
    companion object {
        /** Lab print: side and top border, and the foot, as shares of the photo's short side. */
        const val PRINT_BORDER = 0.045f
        const val PRINT_FOOT = 0.15f

        /** Instant photo: an image of 79 mm in an 88 x 107 mm frame. */
        const val INSTANT_BORDER = 0.06f
        const val INSTANT_FOOT = 0.28f

        /**
         * 35 mm film, scaled to the 24 mm side of the frame: 5.5 mm of film each side of the
         * image, 2 mm between frames, Kodak-standard holes 1.98 x 2.8 mm every 4.75 mm,
         * 2 mm in from the film's edge.
         */
        const val FILM_BAND = 0.229f
        const val FILM_GAP = 0.06f
        const val HOLE_ALONG = 0.0825f
        const val HOLE_ACROSS = 0.116f
        const val HOLE_PITCH = 0.198f
        const val HOLE_EDGE = 0.084f

        fun of(frame: StampFrame, width: Int, height: Int): FrameGeometry = when (frame) {
            StampFrame.NONE -> FrameGeometry(width, height, Box(0f, 0f, width.toFloat(), height.toFloat()))
            StampFrame.PRINT -> paper(width, height, PRINT_BORDER, PRINT_FOOT)
            StampFrame.INSTANT -> paper(width, height, INSTANT_BORDER, INSTANT_FOOT)
            StampFrame.NEGATIVE -> negative(width, height)
        }

        private fun paper(width: Int, height: Int, border: Float, footShare: Float): FrameGeometry {
            val short = min(width, height)
            val b = (short * border).roundToInt()
            val foot = (short * footShare).roundToInt()
            val photo = Box(b.toFloat(), b.toFloat(), width.toFloat(), height.toFloat())
            val canvasHeight = height + b + foot
            return FrameGeometry(
                canvasWidth = width + 2 * b,
                canvasHeight = canvasHeight,
                photo = photo,
                foot = Box(photo.left, photo.bottom, photo.width, canvasHeight - photo.bottom),
            )
        }

        private fun negative(width: Int, height: Int): FrameGeometry {
            val s = min(width, height).toFloat()
            val horizontal = width >= height
            val band = (s * FILM_BAND).roundToInt()
            val gap = (s * FILM_GAP).roundToInt()
            // Work along the film (length) and across it, then map to x/y.
            val imageAlong = if (horizontal) width else height
            val imageAcross = if (horizontal) height else width
            val along = imageAlong + 2 * gap
            val across = imageAcross + 2 * band
            val pitch = s * HOLE_PITCH
            val holeAlong = s * HOLE_ALONG
            val holeAcross = s * HOLE_ACROSS
            val holeEdge = s * HOLE_EDGE
            val count = max(1, floor(along / pitch).toInt())
            val first = (along - (count - 1) * pitch - holeAlong) / 2f
            val holes = ArrayList<Box>(count * 2)
            val edge = ArrayList<Box>(2)
            for (side in 0..1) {
                val acrossStart = if (side == 0) holeEdge else across - holeEdge - holeAcross
                for (i in 0 until count) {
                    holes += oriented(horizontal, first + i * pitch, acrossStart, holeAlong, holeAcross)
                }
                val stripStart = if (side == 0) 0f else across - holeEdge
                edge += oriented(horizontal, 0f, stripStart, along.toFloat(), holeEdge)
            }
            val photo = oriented(horizontal, gap.toFloat(), band.toFloat(), imageAlong.toFloat(), imageAcross.toFloat())
            return FrameGeometry(
                canvasWidth = if (horizontal) along else across,
                canvasHeight = if (horizontal) across else along,
                photo = photo,
                holes = holes,
                edgeText = edge,
                filmHorizontal = horizontal,
            )
        }

        private fun oriented(horizontal: Boolean, along: Float, across: Float, alongSize: Float, acrossSize: Float) =
            if (horizontal) Box(along, across, alongSize, acrossSize) else Box(across, along, acrossSize, alongSize)
    }
}

object StampPlacement {

    /** On a paper foot the date is a touch smaller: it sits on paper, not on the picture. */
    const val PAPER_SCALE = 0.85f

    /** Digit height in pixels for this photo. */
    fun digitHeight(settings: StampSettings, photoWidth: Float, photoHeight: Float): Float {
        val short = min(photoWidth, photoHeight)
        val scale = if (settings.frame.paper) PAPER_SCALE else 1f
        return max(4f, short * settings.size.coerceIn(StampSettings.MIN_SIZE, StampSettings.MAX_SIZE) * scale)
    }

    /** Widest the stamp may be. A long date in a big size shrinks to fit inside the margins. */
    fun maxWidth(settings: StampSettings, geometry: FrameGeometry): Float {
        val photo = geometry.photo
        if (settings.frame.paper) return photo.width
        val margin = min(photo.width, photo.height) * settings.margin
        return max(1f, photo.width - 2 * margin)
    }

    /**
     * Top-left of a text box [textWidth] x [textHeight] for [position].
     * On paper frames the text is centred vertically in the foot and aligned with the
     * photo's left edge, centre or right edge; only the position's left/right part counts.
     */
    fun place(
        geometry: FrameGeometry,
        settings: StampSettings,
        textWidth: Float,
        textHeight: Float,
    ): Box {
        val photo = geometry.photo
        val position = settings.position
        val foot = geometry.foot
        if (settings.frame.paper && foot != null) {
            val x = along(position.h, photo.left, photo.width, textWidth, 0f)
            return Box(x, foot.top + (foot.height - textHeight) / 2f, textWidth, textHeight)
        }
        val margin = min(photo.width, photo.height) * settings.margin
        val x = along(position.h, photo.left, photo.width, textWidth, margin)
        val y = along(position.v, photo.top, photo.height, textHeight, margin)
        return Box(x, y, textWidth, textHeight)
    }

    private fun along(side: Int, start: Float, length: Float, size: Float, margin: Float) = when {
        side < 0 -> start + margin
        side > 0 -> start + length - margin - size
        else -> start + (length - size) / 2f
    }
}

/**
 * How big to decode a photo for stamping. Full resolution whenever memory allows; a
 * 200 MP sensor image would need ~800 MB as a bitmap, so those are scaled down to the
 * largest size that fits [budgetBytes] (4 bytes per pixel).
 */
object DecodeBudget {

    fun targetSize(width: Int, height: Int, budgetBytes: Long): Pair<Int, Int> {
        require(width > 0 && height > 0)
        val maxPixels = budgetBytes / 4
        val pixels = width.toLong() * height
        if (pixels <= maxPixels) return width to height
        val scale = sqrt(maxPixels.toDouble() / pixels)
        val w = max(1, floor(width * scale).toInt())
        val h = max(1, floor(height * scale).toInt())
        return w to h
    }
}

/**
 * File name for a stamped copy: the original's name plus "_stamped", always .jpg.
 *
 * The Android photo picker hides real file names: it reports the gallery id ("93197.jpg")
 * instead, and no API gives the real one. A name made only of digits is treated as hidden,
 * and the copy is named from the date it was taken, the way cameras name files
 * ("IMG_20210307_090501_stamped.jpg"). A typed-in date has no real time, so the frame
 * number fills that place ("IMG_20210307_004_stamped.jpg").
 */
object OutputName {

    fun of(original: String?, fallbackIndex: Int, taken: LocalDateTime? = null, hasTime: Boolean = true): String {
        val base = original
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.')
            ?.replace(Regex("[^A-Za-z0-9._ -]"), "_")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.all(Char::isDigit) }
            ?: taken?.let { fromDate(it, hasTime, fallbackIndex) }
            ?: "photo_${fallbackIndex + 1}"
        return "${base.take(80)}_stamped.jpg"
    }

    private fun fromDate(taken: LocalDateTime, hasTime: Boolean, index: Int): String {
        val day = "%04d%02d%02d".format(Locale.ROOT, taken.year, taken.monthValue, taken.dayOfMonth)
        val tail = if (hasTime) {
            "%02d%02d%02d".format(Locale.ROOT, taken.hour, taken.minute, taken.second)
        } else {
            "%03d".format(Locale.ROOT, index + 1)
        }
        return "IMG_${day}_$tail"
    }
}
