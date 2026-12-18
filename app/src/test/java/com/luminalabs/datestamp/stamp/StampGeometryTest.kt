package com.luminalabs.datestamp.stamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StampGeometryTest {

    @Test fun plainLookCanvasIsThePhoto() {
        val g = FrameGeometry.of(StampLook.CLASSIC, 4000, 3000)
        assertEquals(4000, g.canvasWidth)
        assertEquals(3000, g.canvasHeight)
        assertEquals(Box(0f, 0f, 4000f, 3000f), g.photo)
    }

    @Test fun printLookAddsBorderAndFoot() {
        val g = FrameGeometry.of(StampLook.PRINT, 4000, 3000)
        // border 135, foot 450
        assertEquals(4000 + 270, g.canvasWidth)
        assertEquals(3000 + 135 + 450, g.canvasHeight)
        assertEquals(135f, g.photo.left)
        assertEquals(135f, g.photo.top)
    }

    @Test fun bottomRightSitsInsideMargin() {
        val g = FrameGeometry.of(StampLook.CLASSIC, 4000, 3000)
        val box = StampPlacement.place(g, StampCorner.BOTTOM_RIGHT, frame = false, textWidth = 500f, textHeight = 150f)
        assertEquals(4000f - 135f - 500f, box.left, 0.01f)
        assertEquals(3000f - 135f - 150f, box.top, 0.01f)
    }

    @Test fun topLeft() {
        val g = FrameGeometry.of(StampLook.CLASSIC, 3000, 4000)
        val box = StampPlacement.place(g, StampCorner.TOP_LEFT, frame = false, textWidth = 10f, textHeight = 10f)
        assertEquals(135f, box.left, 0.01f)
        assertEquals(135f, box.top, 0.01f)
    }

    @Test fun printTextIsCentredInFoot() {
        val g = FrameGeometry.of(StampLook.PRINT, 4000, 3000)
        val box = StampPlacement.place(g, StampCorner.TOP_RIGHT, frame = true, textWidth = 400f, textHeight = 100f)
        assertEquals(135f + 4000f - 400f, box.left, 0.01f)
        val footTop = 135f + 3000f
        assertEquals(footTop + (450f - 100f) / 2f, box.top, 0.01f)
    }

    @Test fun textSizeScalesWithShortSide() {
        val s = StampSettings(size = StampSize.MEDIUM)
        assertEquals(3000 * 0.048f, StampPlacement.textSize(s, 4000f, 3000f), 0.01f)
        assertTrue(StampPlacement.textSize(s.copy(look = StampLook.PRINT), 4000f, 3000f) < 3000 * 0.048f)
    }

    @Test fun decodeKeepsFullSizeWhenItFits() {
        assertEquals(4000 to 3000, DecodeBudget.targetSize(4000, 3000, 4000L * 3000 * 4))
    }

    @Test fun decodeScalesHugePhotosKeepingAspect() {
        val (w, h) = DecodeBudget.targetSize(16320, 12240, 128L * 1024 * 1024)
        assertTrue(w.toLong() * h * 4 <= 128L * 1024 * 1024)
        assertEquals(16320.0 / 12240.0, w.toDouble() / h, 0.01)
    }

    @Test fun outputNames() {
        assertEquals("IMG_20210307_090501_stamped.jpg", OutputName.of("IMG_20210307_090501.jpg", 0))
        assertEquals("photo_3_stamped.jpg", OutputName.of(null, 2))
        assertEquals("a_b_stamped.jpg", OutputName.of("a?b.heic", 0))
    }
}
