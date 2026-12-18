package com.luminalabs.datestamp.ui.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.luminalabs.datestamp.render.fontResOf
import com.luminalabs.datestamp.stamp.DateStyle
import com.luminalabs.datestamp.stamp.StampColors
import com.luminalabs.datestamp.stamp.StampEffect
import com.luminalabs.datestamp.stamp.StampFont
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.StampText
import com.luminalabs.datestamp.stamp.TimeMode
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/**
 * The UI's copy of each stamp font. Same files as the renderer; [FontWeight] picks the
 * instance of a variable font (Compose sets the 'wght' axis from it).
 */
private val families: Map<StampFont, FontFamily> by lazy {
    StampFont.entries.associateWith { FontFamily(Font(fontResOf(it), FontWeight(it.weight))) }
}

internal fun stampFamily(font: StampFont): FontFamily = families.getValue(font)

/**
 * A stamp drawn in the UI (look tiles, effect tiles, the Pro sheet): the right font,
 * colour, effect and opacity on the sample date. The loupe shows the real render; this
 * is the small-size stand-in, so it follows the same rules ([StampSettings.drawn] on
 * paper frames, the year tick in a plain face for segment fonts).
 *
 * Decorative: TalkBack reads the tile around it, never the digits.
 */
@Composable
internal fun StampSample(
    settings: StampSettings,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val s = remember(settings) { settings.normalized().drawn() }
    val body = text ?: remember(s.font, s.style, s.order) {
        StampText.of(s.font, s.style, s.order, TimeMode.OFF, false, StampText.SAMPLE, hasTime = true, locale = Locale.getDefault())
    }
    val ink = Color(s.color)
    val contrast = Color(if (StampColors.luminance(s.color) > 0.3) FILM_BLACK else PAPER_CREAM)
    val density = LocalDensity.current
    val strokePx = with(density) { fontSize.toPx() * 0.12f }
    val padX = with(density) { (fontSize.toPx() * 0.45f).toDp() }
    val padY = with(density) { (fontSize.toPx() * 0.2f).toDp() }
    val base = TextStyle(
        fontFamily = stampFamily(s.font),
        fontWeight = FontWeight(s.font.weight),
        fontSize = fontSize,
        lineHeight = 1.2.em,
        letterSpacing = s.font.tracking.em,
    )
    val annotated = remember(body, s.font) { withPlainTick(body, s.font.segment) }

    Box(modifier.alpha(s.opacity).clearAndSetSemantics { }) {
        when (s.effect) {
            StampEffect.GLOW, StampEffect.BLOOM -> Text(
                annotated,
                color = ink,
                style = base.copy(
                    shadow = Shadow(
                        color = ink.copy(alpha = if (s.effect == StampEffect.BLOOM) 0.95f else 0.8f),
                        offset = Offset.Zero,
                        blurRadius = fontSize.value * if (s.effect == StampEffect.BLOOM) 1.1f else 0.55f,
                    ),
                ),
                maxLines = 1,
                softWrap = false,
            )
            StampEffect.SOFT -> Text(
                annotated,
                color = ink.copy(alpha = 0.92f),
                style = base.copy(shadow = Shadow(ink.copy(alpha = 0.6f), Offset.Zero, fontSize.value * 0.3f)),
                maxLines = 1,
                softWrap = false,
            )
            StampEffect.SHADOW -> Text(
                annotated,
                color = ink,
                style = base.copy(shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, fontSize.value * 0.08f), fontSize.value * 0.15f)),
                maxLines = 1,
                softWrap = false,
            )
            StampEffect.FLAT -> Text(annotated, color = ink, style = base, maxLines = 1, softWrap = false)
            StampEffect.OUTLINE -> Box {
                Text(
                    annotated,
                    color = contrast,
                    style = base.copy(drawStyle = Stroke(width = strokePx * 2f)),
                    maxLines = 1,
                    softWrap = false,
                )
                Text(annotated, color = ink, style = base, maxLines = 1, softWrap = false)
            }
            StampEffect.LABEL -> Text(
                annotated,
                color = ink,
                style = base,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .background(contrast.copy(alpha = 0.88f), RoundedCornerShape(percent = 18))
                    .padding(horizontal = padX, vertical = padY),
            )
        }
    }
}

/**
 * The date on a small dark screen, as the camera cards and the unlock sheet show it.
 * Uses [StampSettings.onScreen], so dark ink and paper looks stay readable.
 */
@Composable
internal fun StampScreen(
    settings: StampSettings,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val shown = remember(settings) { settings.onScreen() }
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(Color(SCREEN_HI), Color(SCREEN_LO))))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        StampSample(shown, fontSize)
    }
}

/** The sample date in another format, for the format chips. */
internal fun sampleText(font: StampFont, style: DateStyle, order: StampOrder, locale: Locale = Locale.getDefault()): String =
    StampText.of(font, style, order, TimeMode.OFF, false, StampText.SAMPLE, hasTime = true, locale = locale)

/** DSEG fonts have no apostrophe: draw the year tick in a plain bold face, as the renderer does. */
private fun withPlainTick(body: String, segment: Boolean): AnnotatedString = buildAnnotatedString {
    if (!segment) {
        append(body)
        return@buildAnnotatedString
    }
    for (c in body) {
        if (c == StampText.TICK) {
            withStyle(SpanStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold)) { append(c) }
        } else {
            append(c)
        }
    }
}

private const val FILM_BLACK = 0xFF141210L
private const val PAPER_CREAM = 0xFFF6EFE3L
private const val SCREEN_HI = 0xFF2A2724L
private const val SCREEN_LO = 0xFF141210L
