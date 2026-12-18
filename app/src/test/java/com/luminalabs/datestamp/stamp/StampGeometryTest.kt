package com.luminalabs.datestamp.stamp

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StampGeometryTest {

    private val plain = StampSettings()

    @Test fun noFrameCanvasIsThePhoto() {
        val g = FrameGeometry.of(StampFrame.NONE, 4000, 3000)
        assertEquals(4000, g.canvasWidth)
        assertEquals(3000, g.canvasHeight)
        assertEquals(Box(0f, 0f, 4000f, 3000f), g.photo)
        assertEquals(null, g.foot)
    }

    @Test fun printAddsBorderAndFoot() {
        val g = FrameGeometry.of(StampFrame.PRINT, 4000, 3000)
        // border 3000 x 0.045 = 135, foot 3000 x 0.15 = 450
        assertEquals(4000 + 270, g.canvasWidth)
        assertEquals(3000 + 135 + 450, g.canvasHeight)
        assertEquals(135f, g.photo.left)
        assertEquals(135f, g.photo.top)
        assertEquals(450f, g.foot!!.height, 0.01f)
    }

    @Test fun instantHasADeeperFoot() {
        val print = FrameGeometry.of(StampFrame.PRINT, 3000, 3000)
        val instant = FrameGeometry.of(StampFrame.INSTANT, 3000, 3000)
        assertTrue(instant.foot!!.height > print.foot!!.height)
    }

    @Test fun negativeRunsAlongTheLongSide() {
        val wide = FrameGeometry.of(StampFrame.NEGATIVE, 4000, 3000)
        assertTrue(wide.filmHorizontal)
        assertTrue(wide.canvasWidth > 4000 && wide.canvasHeight > 3000)
        assertTrue(wide.holes.isNotEmpty() && wide.holes.size % 2 == 0)
        assertEquals(2, wide.edgeText.size)
        wide.holes.forEach { assertTrue(it.right <= wide.canvasWidth && it.bottom <= wide.canvasHeight) }
        // Holes stay off the picture.
        wide.holes.forEach { assertTrue(it.bottom <= wide.photo.top || it.top >= wide.photo.bottom) }

        val tall = FrameGeometry.of(StampFrame.NEGATIVE, 3000, 4000)
        assertTrue(!tall.filmHorizontal)
        assertEquals(wide.canvasWidth, tall.canvasHeight)
    }

    @Test fun bottomRightSitsInsideMargin() {
        val g = FrameGeometry.of(StampFrame.NONE, 4000, 3000)
        val box = StampPlacement.place(g, plain, textWidth = 500f, textHeight = 150f)
        assertEquals(4000f - 135f - 500f, box.left, 0.01f)
        assertEquals(3000f - 135f - 150f, box.top, 0.01f)
    }

    @Test fun topLeftAndCentre() {
        val g = FrameGeometry.of(StampFrame.NONE, 3000, 4000)
        val tl = StampPlacement.place(g, plain.copy(position = StampPosition.TOP_LEFT), 10f, 10f)
        assertEquals(135f, tl.left, 0.01f)
        assertEquals(135f, tl.top, 0.01f)
        val c = StampPlacement.place(g, plain.copy(position = StampPosition.CENTER), 100f, 50f)
        assertEquals(1450f, c.left, 0.01f)
        assertEquals(1975f, c.top, 0.01f)
    }

    @Test fun marginFollowsSettings() {
        val g = FrameGeometry.of(StampFrame.NONE, 4000, 3000)
        val box = StampPlacement.place(g, plain.copy(margin = 0.1f), 100f, 100f)
        assertEquals(4000f - 300f - 100f, box.left, 0.01f)
    }

    @Test fun paperTextIsCentredInFoot() {
        val g = FrameGeometry.of(StampFrame.PRINT, 4000, 3000)
        val s = plain.copy(frame = StampFrame.PRINT, position = StampPosition.TOP_RIGHT)
        val box = StampPlacement.place(g, s, textWidth = 400f, textHeight = 100f)
        assertEquals(135f + 4000f - 400f, box.left, 0.01f)
        assertEquals(135f + 3000f + (450f - 100f) / 2f, box.top, 0.01f)
        val centred = StampPlacement.place(g, s.copy(position = StampPosition.BOTTOM_CENTER), 400f, 100f)
        assertEquals(135f + (4000f - 400f) / 2f, centred.left, 0.01f)
    }

    @Test fun digitHeightScalesWithShortSide() {
        assertEquals(3000 * 0.048f, StampPlacement.digitHeight(plain, 4000f, 3000f), 0.01f)
        val paper = plain.copy(frame = StampFrame.PRINT)
        assertEquals(3000 * 0.048f * StampPlacement.PAPER_SCALE, StampPlacement.digitHeight(paper, 4000f, 3000f), 0.01f)
        // Out-of-range sizes are clamped.
        assertEquals(3000 * StampSettings.MAX_SIZE, StampPlacement.digitHeight(plain.copy(size = 5f), 4000f, 3000f), 0.01f)
    }

    @Test fun maxWidthLeavesBothMargins() {
        val g = FrameGeometry.of(StampFrame.NONE, 4000, 3000)
        assertEquals(4000f - 270f, StampPlacement.maxWidth(plain, g), 0.01f)
        val p = FrameGeometry.of(StampFrame.PRINT, 4000, 3000)
        assertEquals(4000f, StampPlacement.maxWidth(plain.copy(frame = StampFrame.PRINT), p), 0.01f)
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

    @Test fun hiddenPickerNamesUseTheTakenDate() {
        val taken = LocalDateTime.of(2021, 3, 7, 9, 5, 1)
        // The photo picker reports the gallery id, not the real name.
        assertEquals("IMG_20210307_090501_stamped.jpg", OutputName.of("93197.jpg", 0, taken))
        assertEquals("IMG_20210307_004_stamped.jpg", OutputName.of("93197.jpg", 3, taken, hasTime = false))
        assertEquals("IMG_20210307_090501_stamped.jpg", OutputName.of(null, 0, taken))
        // A real name always wins.
        assertEquals("Beach day_stamped.jpg", OutputName.of("Beach day.jpg", 0, taken))
        assertEquals("photo_2_stamped.jpg", OutputName.of("1234.jpg", 1))
    }
}
