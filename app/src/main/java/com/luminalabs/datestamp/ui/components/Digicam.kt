package com.luminalabs.datestamp.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.ui.theme.BodyCapsFamily
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.LcdFontFamily
import com.luminalabs.datestamp.ui.theme.OsdText
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import kotlin.random.Random

/*
 * The parts of the camera body. Every screen is built from these, so the app reads as
 * one object: brushed aluminium, raised keys, recessed tracks, a gloss bezel around a
 * black screen, a backlit LCD for numbers and LEDs for state.
 */

// ---- Brushed aluminium --------------------------------------------------------------------

/**
 * Fine horizontal brush lines: a 1 px wide strip of random light and dark rows, repeated
 * down the body. One draw call, no per-line work, so it costs nothing to redraw.
 */
private val brushStrip: ImageBitmap by lazy {
    val rows = 384
    val random = Random(2004)
    val bmp = Bitmap.createBitmap(1, rows, Bitmap.Config.ARGB_8888)
    for (y in 0 until rows) {
        val light = random.nextFloat() < 0.55f
        val a = if (light) (10 + random.nextInt(34)) else (4 + random.nextInt(12))
        val c = if (light) 0xFFFFFF else 0x2A3038
        bmp.setPixel(0, y, (a shl 24) or c)
    }
    bmp.asImageBitmap()
}

/** The body: a vertical aluminium gradient, brush lines and a soft sheen across. */
fun Modifier.brushedAlu(shape: Shape = RectangleShape): Modifier = this
    .clip(shape)
    .drawWithCache {
        val body = Brush.verticalGradient(
            0f to Palette.AluHi,
            0.42f to Palette.AluMid,
            1f to Palette.AluLo,
        )
        val brush = ShaderBrush(ImageShader(brushStrip, TileMode.Repeated, TileMode.Repeated))
        val sheen = Brush.horizontalGradient(
            0f to Color.White.copy(alpha = 0f),
            0.3f to Color.White.copy(alpha = 0.22f),
            0.55f to Color.White.copy(alpha = 0f),
            0.85f to Color.White.copy(alpha = 0.1f),
            1f to Color.White.copy(alpha = 0f),
        )
        onDrawBehind {
            drawRect(body)
            drawRect(brush)
            drawRect(sheen)
        }
    }

/** A thin engraved line: a dark hairline over a light one, like a cut in metal. */
@Composable
fun EngravedRule(modifier: Modifier = Modifier) {
    Canvas(modifier.height(2.dp)) {
        drawLine(Palette.AluShadow.copy(alpha = 0.55f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 1f)
        drawLine(Color.White.copy(alpha = 0.7f), Offset(0f, 1.5f), Offset(size.width, 1.5f), 1f)
    }
}

// ---- Raised keys --------------------------------------------------------------------------

/** The face of a raised aluminium key. Pressed, the light flips: the key looks pushed in. */
private fun Modifier.keyFace(pressed: Boolean, shape: Shape): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val up = Brush.verticalGradient(listOf(Palette.KeyHi, Palette.KeyLo))
    val down = Brush.verticalGradient(listOf(Palette.KeyLo, Palette.AluMid))
    val shadowOutline = shape.createOutline(size, layoutDirection, this)
    val drop = 1.5.dp.toPx()
    onDrawBehind {
        if (!pressed) {
            translate(top = drop) { drawOutline(shadowOutline, Color.Black.copy(alpha = 0.16f)) }
        }
        drawOutline(outline, if (pressed) down else up)
        drawOutline(outline, Palette.AluEdge, style = Stroke(1.dp.toPx()))
        if (!pressed) {
            // Top highlight: a lit edge where the key catches the light.
            drawLine(
                Color.White.copy(alpha = 0.9f),
                Offset(size.height * 0.3f, 1.5.dp.toPx()),
                Offset(size.width - size.height * 0.3f, 1.5.dp.toPx()),
                1.dp.toPx(),
            )
        }
    }
}

/**
 * A raised aluminium key: the secondary action on a screen (Add, Stop, Open gallery).
 * Clear label, at least 48 dp tall, presses in on touch.
 */
@Composable
fun AluButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    minHeight: Dp = 52.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier
            .heightIn(min = minHeight)
            .pressScale(interaction)
            .alpha(if (enabled) 1f else 0.45f)
            .keyFace(pressed && enabled, shape)
            .clip(shape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content,
    )
}

/** Label for an [AluButton]: engraved caps, one line. */
@Composable
fun KeyLabel(text: String, modifier: Modifier = Modifier, color: Color = Palette.Engrave) {
    Text(
        text.uppercase(),
        modifier = modifier,
        fontFamily = BodyCapsFamily,
        fontSize = 12.sp,
        letterSpacing = 0.1.em,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Two aluminium keys side by side at equal widths when both labels fit, stacked full width
 * when either would be cut (narrow phones, large font sizes). Labels are never cut short:
 * the keys move instead. One key alone takes the full width.
 */
@Composable
fun KeyPair(modifier: Modifier = Modifier, gap: Dp = 10.dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { keys, constraints ->
        val width = constraints.maxWidth
        val gapPx = gap.roundToPx()
        if (keys.isEmpty()) return@Layout layout(width, 0) {}
        val shared = (width - gapPx * (keys.size - 1)) / keys.size
        val sideBySide = keys.size > 1 && keys.all { it.maxIntrinsicWidth(Constraints.Infinity) <= shared }
        if (sideBySide) {
            // Equal heights, so the faces line up even if one label is taller.
            val height = keys.maxOf { it.minIntrinsicHeight(shared) }
            val placed = keys.map { it.measure(Constraints.fixed(shared, height)) }
            layout(width, height) {
                placed.forEachIndexed { i, p -> p.place(i * (shared + gapPx), 0) }
            }
        } else {
            val placed = keys.map { it.measure(Constraints.fixedWidth(width)) }
            val height = placed.sumOf { it.height } + gapPx * (placed.size - 1)
            layout(width, height) {
                var y = 0
                placed.forEach { p ->
                    p.place(0, y)
                    y += p.height + gapPx
                }
            }
        }
    }
}

/** A round aluminium key for an icon (back, page arrows). 48 dp touch, 44 dp face. */
@Composable
fun RoundKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .size(48.dp)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .pressScale(interaction, 0.94f)
                .alpha(if (enabled) 1f else 0.4f)
                .keyFace(pressed && enabled, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Palette.Engrave, modifier = Modifier.size(20.dp))
        }
    }
}

// ---- The gloss main button -----------------------------------------------------------------

/**
 * The one main action on a screen (Next, Stamp, Share, Watch a video): a black gloss key
 * with a split highlight, light rims and an orange LED. Pressed, the LED flares and a warm
 * glow rises from the bottom edge, so the press is seen as well as felt.
 *
 * @param title short caps label ("STAMP 24").
 * @param subtitle one plain line under it ("Full resolution, keeps camera data").
 * @param trailing optional small part on the right (a Pro chip, a price window).
 */
@Composable
fun GlossButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    led: Color = Palette.Led,
    minHeight: Dp = 64.dp,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val confirm = rememberConfirm()
    val reduce = rememberReducedMotion()
    val glow by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = if (reduce) snap() else tween(if (pressed) Motion.PRESS else Motion.SMALL, easing = Motion.EaseOut),
        label = "gloss-glow",
    )
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .heightIn(min = minHeight)
            .pressScale(interaction, 0.98f)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val half = size.height / 2f
                val top = Brush.verticalGradient(listOf(Palette.GlossTop, Palette.GlossTopLo), startY = 0f, endY = half)
                val bottom = Brush.verticalGradient(listOf(Palette.GlossBottom, Palette.GlossBottomLo), startY = half, endY = size.height)
                val warm = Brush.verticalGradient(
                    0.45f to Palette.Led.copy(alpha = 0f),
                    1f to Palette.Led.copy(alpha = 0.38f),
                )
                val drop = 2.dp.toPx()
                onDrawBehind {
                    translate(top = drop) { drawOutline(outline, Color.Black.copy(alpha = 0.22f)) }
                    drawOutline(outline, bottom)
                    // Top half of the split gloss, clipped to the key's rounded corners.
                    drawContextClip(outline) { drawRect(top, size = Size(size.width, half)) }
                    if (glow > 0f) drawOutline(outline, warm, alpha = glow)
                    drawOutline(outline, Palette.RimDark, style = Stroke(1.dp.toPx()))
                    drawLine(
                        Palette.RimLight.copy(alpha = 0.55f),
                        Offset(16.dp.toPx(), 1.5.dp.toPx()),
                        Offset(size.width - 16.dp.toPx(), 1.5.dp.toPx()),
                        1.dp.toPx(),
                    )
                }
            }
            .clip(shape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button) {
                confirm()
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LedDot(color = led, lit = enabled, size = 8.dp, flare = glow)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title.uppercase(),
                fontFamily = BodyCapsFamily,
                fontSize = 14.sp,
                letterSpacing = 0.12.em,
                color = if (enabled) Palette.Osd else Palette.OsdLow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    fontFamily = UiFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = if (enabled) Palette.OsdMid else Palette.OsdLow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** Draws [block] clipped to [outline]. */
private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.drawContextClip(
    outline: androidx.compose.ui.graphics.Outline,
    block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
    clipPath(path) { block() }
}

// ---- LEDs and chips -----------------------------------------------------------------------

/**
 * A status LED. Lit, it has a bright core and a soft halo; off, it is a dark lens.
 * [flare] (0..1) widens the halo for a moment, for presses.
 */
@Composable
fun LedDot(color: Color, lit: Boolean, modifier: Modifier = Modifier, size: Dp = 8.dp, flare: Float = 0f) {
    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        val r = this.size.minDimension / 2f
        if (lit) {
            val halo = r * (2.1f + flare * 1.2f)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.45f + flare * 0.3f), color.copy(alpha = 0f)), center, halo),
                radius = halo,
            )
            drawCircle(Brush.radialGradient(listOf(Color.White, color), center = center - Offset(r * 0.3f, r * 0.3f), radius = r * 1.3f), r)
        } else {
            drawCircle(Palette.BezelHi, r)
            drawCircle(Color.Black.copy(alpha = 0.5f), r, style = Stroke(1f))
        }
    }
}

/** The Pro mark: a small gold plate. Shown only to people without Pro. */
@Composable
fun ProChip(modifier: Modifier = Modifier, text: String = "PRO") {
    Box(
        modifier
            .height(18.dp)
            .background(Brush.verticalGradient(listOf(Palette.ProHi, Palette.ProLo)), RoundedCornerShape(5.dp))
            .border(1.dp, Palette.ProLo.copy(alpha = 0.9f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontFamily = BodyCapsFamily, fontSize = 8.5.sp, letterSpacing = 0.1.em, color = Palette.ProInk, maxLines = 1)
    }
}

// ---- Screen bezel and OSD -----------------------------------------------------------------

/**
 * The glossy bezel around the camera screen: a dark gradient ring, a thin rim and a black
 * screen, with a faint glass reflection over what is shown.
 */
@Composable
fun Bezel(
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp,
    ring: Dp = 7.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val outer = RoundedCornerShape(corner)
    val inner = RoundedCornerShape((corner - ring).coerceAtLeast(4.dp))
    Box(
        modifier
            .drawBehind {
                translate(top = 2.dp.toPx()) {
                    drawRoundRect(Color.Black.copy(alpha = 0.2f), cornerRadius = CornerRadius(corner.toPx()))
                }
            }
            .background(
                Brush.verticalGradient(listOf(Palette.BezelHi, Palette.BezelMid, Palette.BezelLo)),
                outer,
            )
            .border(1.dp, Brush.verticalGradient(listOf(Palette.RimDark, Palette.BezelRim)), outer)
            .padding(ring),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(inner)
                .background(Palette.Screen)
                .drawWithContent {
                    drawContent()
                    // Glass: a soft diagonal reflection, strongest at the top left.
                    drawRect(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.07f),
                            0.35f to Color.White.copy(alpha = 0.015f),
                            0.36f to Color.White.copy(alpha = 0f),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                    )
                }
                .border(1.dp, Palette.BezelRim, inner),
            content = content,
        )
    }
}

/** Text on the camera screen, in the pixel font with a hard 1 px shadow. */
@Composable
fun Osd(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Osd,
    fontSize: TextUnit = 11.sp,
    maxLines: Int = 1,
    textAlign: TextAlign? = null,
) {
    val density = LocalDensity.current
    val shadow = remember(density) { with(density) { Shadow(Color.Black, Offset(1.dp.toPx(), 1.dp.toPx()), 0f) } }
    Text(
        text,
        modifier = modifier,
        style = OsdText.copy(fontSize = fontSize, lineHeight = (fontSize.value * 1.35f).sp, shadow = shadow),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
    )
}

// ---- Backlit LCD --------------------------------------------------------------------------

/** A backlit mono LCD window cut into the body, for numbers. */
@Composable
fun LcdWindow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .background(Brush.verticalGradient(listOf(Palette.LcdHi, Palette.LcdLo)), shape)
            .drawWithContent {
                drawContent()
                // The window sits below the body surface: a shadow along its top edge.
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent), endY = 4.dp.toPx()),
                    size = Size(size.width, 4.dp.toPx()),
                )
            }
            .border(1.dp, Palette.AluShadow, shape)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Digits in an LCD window, over the faint unlit "888" a real LCD shows. Only digits,
 * spaces, "-" and "." exist in the segment font; units go in a label next to it.
 */
@Composable
fun LcdDigits(text: String, modifier: Modifier = Modifier, fontSize: TextUnit = 16.sp) {
    LedDateText(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        color = Palette.LcdInk,
        tick = false,
        glow = false,
        ghost = true,
        fontFamily = LcdFontFamily,
    )
}

// ---- Labels -------------------------------------------------------------------------------

/** "CAMERA · 4 OF 19" over an engraved rule, with an optional part on the right. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = EngravedLabel, maxLines = 1, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.width(10.dp))
        EngravedRule(Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(6.dp))
            trailing()
        }
    }
}

/** A plain help line under a control: reading text, not engraved caps. */
@Composable
fun HelpText(text: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    Text(
        text,
        modifier = modifier,
        fontFamily = UiFamily,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = if (warn) Palette.Problem else Palette.EngraveMid,
    )
}

// ---- Switch -------------------------------------------------------------------------------

/**
 * A slide switch cut into the body, like a camera's mode switch: an aluminium thumb with
 * grip lines in a recessed track, OFF and ON engraved at the ends, and a blue LED that
 * lights when it is on. Clicks on each flip.
 */
@Composable
fun SlideSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    enabled: Boolean = true,
) {
    val detent = rememberDetent()
    val reduce = rememberReducedMotion()
    val thumbX by animateDpAsState(
        targetValue = if (checked) 30.dp else 2.dp,
        animationSpec = if (reduce) snap() else tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "switch",
    )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                detent()
                onCheckedChange(it)
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontFamily = UiFamily, fontSize = 15.sp, color = Palette.Engrave, lineHeight = 20.sp)
            if (body != null) {
                Spacer(Modifier.height(2.dp))
                HelpText(body)
            }
        }
        Spacer(Modifier.width(12.dp))
        LedDot(Palette.BlueLed, lit = checked && enabled, size = 7.dp)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(width = 62.dp, height = 30.dp)
                .background(Brush.verticalGradient(listOf(Palette.TrackHi, Palette.TrackLo)), RoundedCornerShape(8.dp))
                .border(1.dp, Palette.AluShadow.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .drawWithContent {
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent), endY = 4.dp.toPx()),
                    )
                    drawContent()
                },
        ) {
            Text(
                "OFF",
                fontFamily = BodyCapsFamily,
                fontSize = 7.sp,
                color = Palette.EngraveMid,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
            )
            Text(
                "ON",
                fontFamily = BodyCapsFamily,
                fontSize = 7.sp,
                color = Palette.EngraveMid,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
            )
            Box(
                Modifier
                    .offset(x = thumbX, y = 2.dp)
                    .size(width = 28.dp, height = 26.dp)
                    .keyFace(false, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(width = 10.dp, height = 12.dp)) {
                    for (i in 0..2) {
                        val x = size.width * (0.15f + 0.35f * i)
                        drawLine(Palette.AluShadow, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                        drawLine(Color.White, Offset(x + 1.dp.toPx(), 0f), Offset(x + 1.dp.toPx(), size.height), 1f)
                    }
                }
            }
        }
    }
}

// ---- Segment track (tabs and small choices) ---------------------------------------------

/**
 * A row of choices in a recessed track; the chosen one sits on a raised aluminium key
 * that slides across. Used for the editor tabs and short choices (date order, time).
 *
 * @param alert options that need attention get an orange LED next to their label.
 */
@Composable
fun <T> SegmentTrack(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: (T) -> String = label,
    alert: (T) -> Boolean = { false },
    enabled: (T) -> Boolean = { true },
    role: Role = Role.RadioButton,
    height: Dp = 46.dp,
    fontSize: TextUnit = 10.5.sp,
) {
    val detent = rememberDetent()
    val reduce = rememberReducedMotion()
    val index = options.indexOf(selected).coerceAtLeast(0)
    val shape = RoundedCornerShape(12.dp)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(listOf(Palette.TrackHi, Palette.TrackLo)), shape)
            .border(1.dp, Palette.AluShadow.copy(alpha = 0.55f), shape)
            .drawWithContent {
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent), endY = 5.dp.toPx()))
                drawContent()
            }
            .padding(3.dp),
    ) {
        val segment = maxWidth / options.size
        val keyX by animateDpAsState(
            targetValue = segment * index,
            animationSpec = if (reduce) snap() else tween(Motion.SMALL + 40, easing = Motion.EaseInOut),
            label = "segment-key",
        )
        Box(
            Modifier
                .offset { IntOffset(keyX.roundToPx(), 0) }
                .width(segment)
                .fillMaxHeight()
                .keyFace(false, RoundedCornerShape(9.dp)),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                val on = enabled(option)
                val tint by animateColorAsState(
                    if (isSelected) Palette.Engrave else Palette.EngraveMid,
                    animationSpec = tween(Motion.SMALL),
                    label = "segment-label",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .alpha(if (on) 1f else 0.4f)
                        .selectable(
                            selected = isSelected,
                            enabled = on,
                            role = role,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!isSelected) {
                                detent()
                                onSelect(option)
                            }
                        }
                        .semantics { contentDescription = description(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label(option).uppercase(),
                            fontFamily = BodyCapsFamily,
                            fontSize = fontSize,
                            letterSpacing = 0.08.em,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                        if (alert(option)) {
                            Spacer(Modifier.width(4.dp))
                            LedDot(Palette.Led, lit = true, size = 5.dp)
                        }
                    }
                }
            }
        }
    }
}

// ---- Camera menu list ---------------------------------------------------------------------

/**
 * A menu on the camera screen: dark rows, the chosen one on a blue highlight bar, the way
 * camera menus looked in the 2000s. [content] draws the right side of each row.
 */
@Composable
fun <T> ScreenMenu(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    description: (T) -> String = label,
    content: @Composable RowScope.(T, Boolean) -> Unit = { _, _ -> },
) {
    val detent = rememberDetent()
    Bezel(modifier.fillMaxWidth(), corner = 14.dp, ring = 5.dp) {
        Column(Modifier.fillMaxWidth().padding(4.dp).selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                val on = enabled(option)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) Brush.verticalGradient(listOf(Palette.SelectHi, Palette.SelectLo))
                            else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                        )
                        .alpha(if (on) 1f else 0.38f)
                        .selectable(
                            selected = isSelected,
                            enabled = on,
                            role = Role.RadioButton,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!isSelected) {
                                detent()
                                onSelect(option)
                            }
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = description(option)
                            if (!on) stateDescription = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (isSelected) "▸" else " ",
                        style = OsdText,
                        color = Palette.Osd,
                        modifier = Modifier.width(14.dp).clearAndSetSemantics { },
                    )
                    Text(
                        label(option),
                        fontFamily = UiFamily,
                        fontSize = 14.5.sp,
                        color = if (isSelected) Palette.Osd else Palette.OsdMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clearAndSetSemantics { },
                    )
                    content(option, isSelected)
                }
            }
        }
    }
}

/** Used where a style needs only the type, not the full engraved label colour. */
val KeyCaps = TextStyle(fontFamily = BodyCapsFamily, fontSize = 11.sp, letterSpacing = 0.1.em)

/** The face of a raised key, for parts that draw their own content (cards, the d-pad). */
fun Modifier.raisedKey(pressed: Boolean = false, shape: Shape): Modifier = keyFace(pressed, shape)
