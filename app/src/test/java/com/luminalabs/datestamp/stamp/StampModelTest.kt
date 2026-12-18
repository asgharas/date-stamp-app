package com.luminalabs.datestamp.stamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StampModelTest {

    @Test fun freeAndProSplit() {
        assertEquals(8, StampFont.entries.count { !it.pro })
        assertEquals(9, StampFont.entries.count { it.pro })
        assertEquals(7, StampColors.FREE.size)
        assertEquals(8, StampColors.PRO.size)
        assertEquals(4, StampEffect.entries.count { !it.pro })
        assertEquals(3, StampEffect.entries.count { it.pro })
        assertEquals(1, StampFrame.entries.count { !it.pro })
        assertEquals(9, StampLook.entries.count { !it.pro })
        assertEquals(10, StampLook.entries.count { it.pro })
    }

    @Test fun everyLookIsFoundAgainFromItsParts() {
        StampLook.entries.forEach { look ->
            assertEquals(look, look.settings.look)
            assertEquals(look.pro, look.settings.needsPro)
        }
    }

    @Test fun everyLookUsesAStyleItsFontCanDraw() {
        StampLook.entries.forEach { assertTrue(it.name, it.style.supportedBy(it.font)) }
    }

    @Test fun changingOnePartMakesACustomMix() {
        val s = StampLook.CLASSIC.settings.copy(color = StampColors.custom(200f, 0.5f))
        assertNull(s.look)
        assertTrue(s.needsPro)
    }

    @Test fun normalizedFixesStyleAndClamps() {
        val s = StampSettings(font = StampFont.LCD, style = DateStyle.WORDS, size = 9f, margin = -1f, opacity = 0f).normalized()
        assertEquals(DateStyle.CAMERA, s.style)
        assertEquals(StampSettings.MAX_SIZE, s.size)
        assertEquals(StampSettings.MIN_MARGIN, s.margin)
        assertEquals(StampSettings.MIN_OPACITY, s.opacity)
    }

    @Test fun fallbacks() {
        assertEquals(DateStyle.DASHES, DateStyle.SLASHES.fallbackFor(StampFont.LCD))
        assertEquals(DateStyle.MONTH, DateStyle.WORDS.fallbackFor(StampFont.ALPHA))
        assertEquals(DateStyle.SLASHES, DateStyle.SLASHES.fallbackFor(StampFont.ALPHA))
        assertEquals(DateStyle.WEEKDAY, DateStyle.WEEKDAY.fallbackFor(StampFont.SCRIPT))
    }

    @Test fun withoutProIsFreeAndKeepsFreeParts() {
        StampLook.entries.forEach { look ->
            val free = look.settings.copy(size = 0.06f, position = StampPosition.TOP_LEFT).withoutPro()
            assertFalse(look.name, free.needsPro)
            assertEquals(0.06f, free.size)
            assertEquals(StampPosition.TOP_LEFT, free.position)
        }
        val alreadyFree = StampLook.TYPED.settings
        assertEquals(alreadyFree, alreadyFree.withoutPro())
        assertFalse(StampSettings(color = StampColors.custom(120f, 0.5f)).withoutPro().needsPro)
    }

    @Test fun withoutProLiftsPaperInkOffTheFrame() {
        // Instant prints black on its white border. The free swap drops the border, so the
        // date must turn light again or it can't be read on a dark photo.
        val instant = StampLook.INSTANT.settings.withoutPro()
        assertEquals(StampFrame.NONE, instant.frame)
        assertEquals(StampColors.WHITE, instant.color)
        assertEquals(StampEffect.SHADOW, instant.effect)
        assertEquals(StampLook.HAND, instant.look)
        val print = StampLook.PRINT.settings.withoutPro()
        assertTrue(StampColors.luminance(print.color) > 0.4)
        assertEquals(StampEffect.SHADOW, print.effect)
        // A dark colour with no paper frame is the user's choice and stays.
        val dark = StampSettings(color = StampColors.BLACK, effect = StampEffect.FLAT, font = StampFont.MARKER).withoutPro()
        assertEquals(StampColors.BLACK, dark.color)
        assertEquals(StampEffect.FLAT, dark.effect)
    }

    @Test fun paperPrintsInInk() {
        val glow = StampSettings(color = StampColors.WHITE, effect = StampEffect.GLOW, frame = StampFrame.PRINT)
        val drawn = glow.drawn()
        assertEquals(StampEffect.FLAT, drawn.effect)
        assertEquals(StampColors.INK, drawn.color)
        assertTrue(glow.inkOnPaper)
        // A dark colour keeps its colour; only the light effect goes.
        val black = glow.copy(color = StampColors.BLACK).drawn()
        assertEquals(StampColors.BLACK, black.color)
        // No frame: drawn as chosen.
        val plain = glow.copy(frame = StampFrame.NONE)
        assertEquals(plain, plain.drawn())
        assertFalse(plain.inkOnPaper)
    }

    @Test fun customColourRoundTrips() {
        for (hue in listOf(0f, 35f, 120f, 200f, 300f)) {
            for (shade in listOf(0.2f, 0.5f, 0.8f)) {
                val (h, s) = StampColors.hueShadeOf(StampColors.custom(hue, shade))
                assertEquals("hue $hue/$shade", hue, h, 2f)
                assertEquals("shade $hue/$shade", shade, s, 0.02f)
            }
        }
        val pale = StampColors.custom(0f, 1f)
        assertTrue(StampColors.luminance(pale) < 1.0)
        assertTrue(StampColors.luminance(StampColors.custom(0f, 0f)) > 0.0)
    }

    @Test fun idsRoundTrip() {
        StampFont.entries.forEach { assertEquals(it, StampFont.fromId(it.id)) }
        StampEffect.entries.forEach { assertEquals(it, StampEffect.fromId(it.id)) }
        DateStyle.entries.forEach { assertEquals(it, DateStyle.fromId(it.id)) }
        StampFrame.entries.forEach { assertEquals(it, StampFrame.fromId(it.id)) }
        StampLook.entries.forEach { assertEquals(it, StampLook.fromId(it.id)) }
        StampPosition.entries.forEach { assertEquals(it, StampPosition.fromId(it.id)) }
        assertNull(StampLook.fromId("gone"))
        assertEquals(StampPosition.BOTTOM_RIGHT, StampPosition.fromId(null))
        assertEquals(StampOrder.YMD, StampOrder.fromId(null))
    }

    @Test fun idsAreUnique() {
        assertEquals(StampFont.entries.size, StampFont.entries.map { it.id }.toSet().size)
        assertEquals(StampLook.entries.size, StampLook.entries.map { it.id }.toSet().size)
        assertEquals(15, (StampColors.FREE + StampColors.PRO).map { it.id }.toSet().size)
    }

    @Test fun everyLookReadsOnTheDarkScreen() {
        for (look in StampLook.entries) {
            val shown = look.settings.onScreen()
            assertEquals(look.name, StampFrame.NONE, shown.frame)
            if (shown.effect != StampEffect.LABEL) {
                assertTrue(
                    "${look.name} is too dark on screen",
                    StampColors.luminance(shown.color) >= StampSettings.SCREEN_MIN_LUMINANCE,
                )
            }
        }
    }

    @Test fun onScreenKeepsLightColoursAndLiftsDarkOnes() {
        assertEquals(StampColors.ORANGE, StampLook.CLASSIC.settings.onScreen().color)
        assertEquals(StampColors.RED, StampLook.RED.settings.onScreen().color)
        assertEquals(StampColors.CREAM, StampLook.INSTANT.settings.onScreen().color)
        assertEquals(StampColors.CREAM, StampLook.PRINT.settings.onScreen().color)
        // A deep custom blue keeps its hue and pales until it reads.
        val deepBlue = StampColors.custom(230f, 0.1f)
        val lifted = StampSettings(color = deepBlue).onScreen().color
        assertTrue(StampColors.luminance(lifted) >= StampSettings.SCREEN_MIN_LUMINANCE)
        assertEquals(230f, StampColors.hueShadeOf(lifted).first, 3f)
        // Every custom colour reads.
        for (hue in 0..359 step 15) for (step in 0..10) {
            val c = StampSettings(color = StampColors.custom(hue.toFloat(), step / 10f)).onScreen().color
            assertTrue("hue $hue shade $step", StampColors.luminance(c) >= StampSettings.SCREEN_MIN_LUMINANCE)
        }
    }
}
