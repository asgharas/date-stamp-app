package com.luminalabs.datestamp.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.data.LedDate
import com.luminalabs.datestamp.ui.theme.LedFontFamily
import com.luminalabs.datestamp.ui.theme.Palette

/**
 * A date-back imprint in the UI: lit segment digits with a soft glow, optionally over
 * the faint unlit "88 88 88" a real LCD shows (the frame counter and empty state use it;
 * stamps on photos don't, because film never recorded unlit segments).
 *
 * Both layers are laid out once, with the same style, from strings of the same width, and
 * drawn at the same origin in one draw pass. So the lit digits always sit exactly on their
 * unlit segments, at any size. (Two separate Text nodes could drift apart at large sizes.)
 *
 * @param text segment text ("!" = blank cell). Any "'" is drawn as the year tick in the
 *   UI face, since DSEG has no apostrophe.
 * @param tick prepends a year tick (for [LedDate.classic] text, which has none).
 * @param ghost draw the unlit segments behind the lit ones.
 */
@Composable
fun LedDateText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp,
    color: Color = Palette.Led,
    lit: Boolean = true,
    tick: Boolean = true,
    glow: Boolean = true,
    ghost: Boolean = true,
    fontFamily: FontFamily = LedFontFamily,
) {
    val body = if (tick) "'$text" else text
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = remember(fontSize, fontFamily) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = 1.15.em,
            letterSpacing = 0.04.em,
        )
    }
    val ghostLayout = remember(body, color, style, measurer, density) {
        measurer.measure(
            text = annotated(LedDate.ghostOf(body), digitColor = color.copy(alpha = GHOST_ALPHA), tickColor = Color.Transparent),
            style = style,
            softWrap = false,
            maxLines = 1,
            density = density,
        )
    }
    val litLayout = remember(body, color, style, measurer, density) {
        measurer.measure(
            text = annotated(body, digitColor = color, tickColor = color),
            style = style,
            softWrap = false,
            maxLines = 1,
            density = density,
        )
    }
    // The glow scales with the drawn size, so a 64 sp hero and a 10 sp badge look like the same LED.
    val glowPx = with(density) { (if (fontSize.isSp) fontSize else 14.sp).toPx() } * GLOW_PER_PX
    val width = maxOf(ghostLayout.size.width, litLayout.size.width)
    val height = maxOf(ghostLayout.size.height, litLayout.size.height)
    Spacer(
        modifier
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .drawBehind {
                if (ghost || !lit) drawText(ghostLayout)
                if (lit) {
                    if (glow) {
                        drawText(litLayout, shadow = Shadow(color = color.copy(alpha = 0.8f), offset = Offset.Zero, blurRadius = glowPx))
                    } else {
                        drawText(litLayout)
                    }
                }
            },
    )
}

private fun annotated(body: String, digitColor: Color, tickColor: Color): AnnotatedString =
    buildAnnotatedString {
        for (c in body) {
            if (c == '\'') {
                withStyle(SpanStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, color = tickColor)) {
                    append(c)
                }
            } else {
                withStyle(SpanStyle(color = digitColor)) { append(c) }
            }
        }
    }

/** Unlit segments on real date backs are just visible; any stronger reads as noise. */
private const val GHOST_ALPHA = 0.12f

/** Glow radius as a share of the font size in pixels (about what 0.55 px per sp gave at 2.6x density). */
private const val GLOW_PER_PX = 0.21f
