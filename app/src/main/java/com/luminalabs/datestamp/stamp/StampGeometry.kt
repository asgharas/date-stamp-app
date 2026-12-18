package com.luminalabs.datestamp.stamp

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
 * Where the photo sits on the output canvas. For most looks the canvas is the photo.
 * The print look adds a white border, wider at the bottom like a lab print, and the
 * date goes in that bottom margin.
 */
data class FrameGeometry(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val photo: Box,
) {
    companion object {
        /** Side and top border as a share of the short side. */
        const val BORDER = 0.045f

        /** Bottom margin as a share of the short side: room for the date line. */
        const val FOOT = 0.15f

        fun of(look: StampLook, width: Int, height: Int): FrameGeometry {
            if (!look.frame) return FrameGeometry(width, height, Box(0f, 0f, width.toFloat(), height.toFloat()))
            val short = min(width, height)
            val b = (short * BORDER).roundToInt()
            val foot = (short * FOOT).roundToInt()
            return FrameGeometry(
                canvasWidth = width + 2 * b,
                canvasHeight = height + b + foot,
                photo = Box(b.toFloat(), b.toFloat(), width.toFloat(), height.toFloat()),
            )
        }
    }
}

object StampPlacement {

    /** Gap from the photo's edge, as a share of the short side (real date backs sat ~4–5 % in). */
    const val MARGIN = 0.045f

    /** Text size in pixels for this photo. Print looks are a touch smaller: they sit on paper. */
    fun textSize(settings: StampSettings, photoWidth: Float, photoHeight: Float): Float {
        val short = min(photoWidth, photoHeight)
        val scale = if (settings.look.frame) 0.85f else 1f
        return max(6f, short * settings.size.fraction * scale)
    }

    /**
     * Top-left of a text box [textWidth] x [textHeight] for [corner].
     * On framed looks the text is centred vertically in the bottom margin and aligned
     * with the photo's left or right edge, whatever the corner's top/bottom half says.
     */
    fun place(
        geometry: FrameGeometry,
        corner: StampCorner,
        frame: Boolean,
        textWidth: Float,
        textHeight: Float,
    ): Box {
        val photo = geometry.photo
        val short = min(photo.width, photo.height)
        if (frame) {
            val footTop = photo.bottom
            val footHeight = geometry.canvasHeight - footTop
            val x = if (corner.isStart) photo.left else photo.right - textWidth
            return Box(x, footTop + (footHeight - textHeight) / 2f, textWidth, textHeight)
        }
        val margin = short * MARGIN
        val x = if (corner.isStart) photo.left + margin else photo.right - margin - textWidth
        val y = if (corner.isTop) photo.top + margin else photo.bottom - margin - textHeight
        return Box(x, y, textWidth, textHeight)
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

/** File name for a stamped copy: the original's name plus "_stamped", always .jpg. */
object OutputName {

    fun of(original: String?, fallbackIndex: Int): String {
        val base = original
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.')
            ?.replace(Regex("[^A-Za-z0-9._ -]"), "_")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "photo_${fallbackIndex + 1}"
        return "${base.take(80)}_stamped.jpg"
    }
}
