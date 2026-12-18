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
 * A film date-back imprint: lit seven-segment digits over the faint unlit "88 88 88"
 * a real LCD shows, with a soft glow. The same component draws the empty-state hero,
 * the badge on each photo tile, and (dimmed) the loading placeholder.
 *
 * @param text DSEG7 text from [LedDate] ("!" = blank cell).
 * @param lit false draws only the unlit segments (used while a date is being read).
 * @param tick draws the year apostrophe of classic date backs. DSEG7 has no apostrophe,
 *   so it is set in the UI face; the unlit layer reserves the same width so digits align.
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
) {
    val ghostColor = color.copy(alpha = GHOST_ALPHA)
    val base = remember(fontSize) {
        TextStyle(
            fontFamily = LedFontFamily,
            fontSize = fontSize,
            lineHeight = 1.15.em,
            letterSpacing = 0.04.em,
        )
    }
    val ghost = remember(text, tick, ghostColor) {
        annotated(LedDate.ghostOf(text), tick, digitColor = ghostColor, tickColor = Color.Transparent)
    }
    val lights = remember(text, tick, color) {
        annotated(text, tick, digitColor = color, tickColor = color)
    }
    Box(modifier) {
        Text(text = ghost, style = base, maxLines = 1, softWrap = false)
        if (lit) {
            val glowStyle = if (glow) {
                base.copy(
                    shadow = Shadow(
                        color = color.copy(alpha = 0.75f),
                        offset = Offset.Zero,
                        blurRadius = fontSize.value * GLOW_PER_SP,
                    ),
                )
            } else {
                base
            }
            Text(text = lights, style = glowStyle, maxLines = 1, softWrap = false)
        }
    }
}

private fun annotated(body: String, tick: Boolean, digitColor: Color, tickColor: Color): AnnotatedString =
    buildAnnotatedString {
        if (tick) {
            withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    color = tickColor,
                ),
            ) { append('\'') }
        }
        withStyle(SpanStyle(color = digitColor)) { append(body) }
    }

/** Unlit segments on real date backs are just visible; any stronger reads as noise. */
private const val GHOST_ALPHA = 0.10f

/** Glow radius scales with size so a 64 sp hero and a 12 sp badge look like the same LED. */
private const val GLOW_PER_SP = 0.55f
