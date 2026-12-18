package com.luminalabs.datestamp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import kotlin.random.Random

/** Sprocket hole size and pitch: 35 mm proportions, scaled to the strip. */
private val HoleWidth = 6.dp
private val HoleHeight = 4.5.dp
private val HolePitch = 11.dp

/** Draws a row of sprocket holes centred on [centerY], showing the lightbox through the film. */
fun DrawScope.sprocketRow(centerY: Float, color: Color = Palette.Sprocket) {
    val w = HoleWidth.toPx()
    val h = HoleHeight.toPx()
    val pitch = HolePitch.toPx()
    val radius = CornerRadius(1.2.dp.toPx())
    var x = pitch / 2f - w / 2f
    while (x + w <= size.width) {
        drawRoundRect(color = color, topLeft = Offset(x, centerY - h / 2f), size = Size(w, h), cornerRadius = radius)
        x += pitch
    }
}

/**
 * One frame of a contact-sheet strip: film base with sprocket holes above and below the
 * picture, and the orange edge print (frame number, an arrow, the frame's note) under it.
 * Cells sit edge to edge in a row so a row reads as one strip.
 */
@Composable
fun FilmCell(
    frameNumber: Int,
    edgeNote: String?,
    edgeNoteColor: Color,
    modifier: Modifier = Modifier,
    picture: @Composable BoxScope.() -> Unit,
) {
    Column(modifier.background(Palette.Film)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .drawBehind { sprocketRow(size.height / 2f) },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp),
            content = picture,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .drawBehind { sprocketRow(size.height - 7.dp.toPx()) },
        ) {
            Row(
                Modifier
                    .padding(start = 6.dp, end = 6.dp, top = 2.dp)
                    .clearAndSetSemantics { },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "▸$frameNumber",
                    style = LabelMono.copy(fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 0.04.sp),
                    color = Palette.EdgePrint,
                    maxLines = 1,
                )
                if (edgeNote != null) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = edgeNote,
                        style = LabelMono.copy(fontSize = 8.sp, lineHeight = 11.sp),
                        color = edgeNoteColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * The camera back: a dark body panel docked at the bottom, holding the LCD counter and
 * the screen's one main action. It is the single loud element on each paper screen.
 */
@Composable
fun CameraBack(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
        color = Palette.Film,
        contentColor = Palette.OnFilm,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Frame counter in an LCD window, like the exposure counter on a film camera's top plate.
 * Digits change instantly (an LCD has no tween); a brief dim-and-relight confirms it.
 */
@Composable
fun LcdCounter(
    value: Int,
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    digits: Int = 3,
) {
    val flicker = remember { Animatable(1f) }
    LaunchedEffect(value) {
        flicker.snapTo(0.45f)
        flicker.animateTo(1f, tween(durationMillis = 140, easing = Motion.EaseOut))
    }
    val shown = value.coerceIn(0, pow10(digits) - 1).toString().padStart(digits, '0')
    Column(
        modifier = modifier
            .background(Palette.Lcd, RoundedCornerShape(8.dp))
            .border(1.dp, Palette.FilmLine, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.End,
    ) {
        LedDateText(
            text = shown,
            fontSize = 22.sp,
            tick = false,
            modifier = Modifier.alpha(flicker.value),
        )
        Text(text = label, style = LabelMono.copy(fontSize = 8.sp, lineHeight = 10.sp), color = Palette.OnFilmLow)
    }
}

private fun pow10(n: Int): Int {
    var r = 1
    repeat(n) { r *= 10 }
    return r
}

/**
 * A flat, plate-like button: camera controls are machined plates, not pills.
 * Presses settle to 97 % for feedback.
 */
@Composable
fun PlateButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = Palette.Ink,
    content: Color = Palette.Paper,
    outline: Color? = null,
    shape: Shape = MaterialTheme.shapes.small,
    minHeight: Dp = 52.dp,
    padding: PaddingValues = PaddingValues(horizontal = 20.dp),
    label: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = minHeight)
            .pressScale(interaction),
        shape = shape,
        color = if (enabled) container else container.copy(alpha = 0.35f),
        contentColor = if (enabled) content else content.copy(alpha = 0.6f),
        border = outline?.let { androidx.compose.foundation.BorderStroke(1.dp, it) },
        interactionSource = interaction,
    ) {
        CompositionLocalProvider(LocalContentColor provides (if (enabled) content else content.copy(alpha = 0.6f))) {
            Row(
                modifier = Modifier
                    .heightIn(min = minHeight)
                    .padding(padding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = label,
            )
        }
    }
}

/**
 * Paper grain: a tiny tile of random specks repeated over the ground, at a few percent
 * opacity. Gives the lightbox paper a surface without an image asset.
 */
@Composable
fun rememberGrain(): ImageBitmap = remember {
    val size = 96
    val random = Random(7)
    val pixels = IntArray(size * size) {
        val a = random.nextInt(0, 46)
        val v = if (random.nextBoolean()) 0 else 255
        (a shl 24) or (v shl 16) or (v shl 8) or v
    }
    android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

fun Modifier.paperGrain(grain: ImageBitmap, alpha: Float = 0.35f): Modifier = drawBehind {
    drawRect(brush = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated)), alpha = alpha)
}

/** Section heading on paper: mono caps with a hairline, like a lab order form. */
@Composable
fun FormHeading(text: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text = text.uppercase(), style = LabelMono, color = Palette.InkMid)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Palette.PaperEdge),
        )
    }
}

/** A tray on the paper: slightly deeper paper with a hairline edge. */
@Composable
fun Tray(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .background(Palette.PaperDeep, MaterialTheme.shapes.medium)
            .border(1.dp, Palette.PaperEdge, MaterialTheme.shapes.medium)
            .padding(16.dp),
        content = content,
    )
}
