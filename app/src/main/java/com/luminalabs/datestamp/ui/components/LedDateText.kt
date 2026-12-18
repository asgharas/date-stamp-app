package com.luminalabs.datestamp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    val base = remember(fontSize, fontFamily) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = 1.15.em,
            letterSpacing = 0.04.em,
        )
    }
    val ghostText = remember(body, color) {
        annotated(LedDate.ghostOf(body), digitColor = color.copy(alpha = GHOST_ALPHA), tickColor = Color.Transparent)
    }
    val lights = remember(body, color) { annotated(body, digitColor = color, tickColor = color) }
    Box(modifier) {
        if (ghost || !lit) Text(text = ghostText, style = base, maxLines = 1, softWrap = false)
        if (lit) {
            val style = if (glow) {
                base.copy(
                    shadow = Shadow(
                        color = color.copy(alpha = 0.8f),
                        offset = Offset.Zero,
                        blurRadius = fontSize.value * GLOW_PER_SP,
                    ),
                )
            } else {
                base
            }
            Text(text = lights, style = style, maxLines = 1, softWrap = false)
        }
    }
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

/** Glow radius scales with size so a 64 sp hero and a 10 sp badge look like the same LED. */
private const val GLOW_PER_SP = 0.55f
