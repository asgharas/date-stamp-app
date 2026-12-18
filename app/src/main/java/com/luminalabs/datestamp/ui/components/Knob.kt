package com.luminalabs.datestamp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.ui.theme.BodyCapsFamily
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The dial turns through 270°: from 7:30 to 4:30, like a camera mode dial. */
private const val SWEEP = 270f
private const val START = 135f

/**
 * A machined aluminium knob for a number: turn it by dragging (up or right raises the
 * value), or tap − and + for one step at a time (hold to repeat). Every step clicks and
 * ticks the phone's haptic, so the value can be set by feel.
 *
 * The value lives on a fixed grid of [steps] + 1 positions across [range]; the knob only
 * ever reports values on that grid.
 *
 * @param display the number shown in the LCD window (digits only, the LCD font has no
 *   letters); [unit] is printed next to it.
 * @param spoken what TalkBack says for the value ("54 percent").
 * @param ring optional brush for the track around the dial (the hue knob shows the hues).
 */
@Composable
fun Knob(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    display: (Float) -> String,
    spoken: (Float) -> String,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    enabled: Boolean = true,
    ring: Brush? = null,
    dial: Dp = 64.dp,
) {
    require(steps > 0)
    val span = range.endInclusive - range.start
    fun indexOf(v: Float): Int = (((v - range.start) / span) * steps).roundToInt().coerceIn(0, steps)
    fun valueOf(i: Int): Float = range.start + span * i / steps

    val index = indexOf(value)
    val currentIndex by rememberUpdatedState(index)
    val change by rememberUpdatedState(onValueChange)
    val detent = rememberDetent()
    val reduce = rememberReducedMotion()
    var dragging by remember { mutableStateOf(false) }

    fun stepTo(i: Int) {
        val next = i.coerceIn(0, steps)
        if (next != currentIndex) {
            detent()
            change(valueOf(next))
        }
    }

    val fraction by animateFloatAsState(
        targetValue = index.toFloat() / steps,
        animationSpec = if (dragging || reduce) snap() else tween(Motion.PRESS, easing = Motion.EaseOut),
        label = "knob",
    )
    val density = LocalDensity.current
    // A full turn of the dial takes about 220 dp of finger travel; at least 6 dp a step so
    // a fine knob (many steps) can still be set one step at a time.
    val pxPerStep = with(density) { maxOf(220.dp.toPx() / steps, 6.dp.toPx()) }

    Column(
        modifier
            .widthIn(min = 96.dp)
            .alpha(if (enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label.uppercase(), style = EngravedLabel, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
        Spacer(Modifier.height(6.dp))
        Canvas(
            Modifier
                .size(dial + 14.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = spoken(valueOf(index))
                    progressBarRangeInfo = ProgressBarRangeInfo(valueOf(index), range, steps - 1)
                    if (!enabled) disabled()
                    if (enabled) {
                        setProgress { target ->
                            stepTo(indexOf(target.coerceIn(range.start, range.endInclusive)))
                            true
                        }
                    }
                }
                .pointerInput(enabled, steps) {
                    if (!enabled) return@pointerInput
                    var carry = 0f
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            carry = 0f
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, amount ->
                        change.consume()
                        carry += amount.x - amount.y
                        val whole = (carry / pxPerStep).toInt()
                        if (whole != 0) {
                            carry -= whole * pxPerStep
                            stepTo(currentIndex + whole)
                        }
                    }
                },
        ) {
            val c = center
            val face = dial.toPx() / 2f
            val tickIn = face + 2.dp.toPx()
            val tickOut = face + 6.dp.toPx()

            // Track ring (the hue knob paints its colours here).
            if (ring != null) {
                drawArc(
                    ring,
                    startAngle = START,
                    sweepAngle = SWEEP,
                    useCenter = false,
                    topLeft = Offset(c.x - (tickIn + 2.dp.toPx()), c.y - (tickIn + 2.dp.toPx())),
                    size = androidx.compose.ui.geometry.Size((tickIn + 2.dp.toPx()) * 2, (tickIn + 2.dp.toPx()) * 2),
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                // Engraved scale: a tick for each step (or every few steps when there are many).
                val every = when {
                    steps <= 12 -> 1
                    steps <= 30 -> 2
                    steps <= 60 -> 5
                    else -> 10
                }
                for (i in 0..steps step every) {
                    val a = Math.toRadians((START + SWEEP * i / steps).toDouble())
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    val lit = i <= index
                    drawLine(
                        if (lit) Palette.Engrave else Palette.AluEdge,
                        c + dir * tickIn,
                        c + dir * (if (i == 0 || i == steps) tickOut + 1.dp.toPx() else tickOut),
                        strokeWidth = if (lit) 1.6.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Drop shadow, then the knob body: a dark knurled rim and a machined face.
            drawCircle(Color.Black.copy(alpha = 0.22f), face, c + Offset(0f, 2.dp.toPx()))
            drawCircle(
                Brush.verticalGradient(listOf(Palette.BezelHi, Palette.BezelLo), startY = c.y - face, endY = c.y + face),
                face,
                c,
            )
            val knurls = 36
            for (k in 0 until knurls) {
                val a = Math.toRadians((360.0 * k / knurls) + fraction * SWEEP)
                val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(Color.White.copy(alpha = 0.10f), c + dir * (face - 3.dp.toPx()), c + dir * face, 1f)
            }
            val cap = face - 4.dp.toPx()
            // Machined cap: a conic sheen gives the concentric "turned metal" look.
            drawCircle(
                Brush.sweepGradient(
                    0f to Palette.AluHi,
                    0.13f to Palette.AluLo,
                    0.25f to Palette.KeyHi,
                    0.38f to Palette.AluMid,
                    0.5f to Palette.AluHi,
                    0.63f to Palette.AluLo,
                    0.75f to Palette.KeyHi,
                    0.88f to Palette.AluMid,
                    1f to Palette.AluHi,
                    center = c,
                ),
                cap,
                c,
            )
            drawCircle(Palette.AluShadow, cap, c, style = Stroke(1.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.6f), cap - 1.dp.toPx(), c, style = Stroke(0.8f))

            // Pointer: an engraved line and an orange dot, turned to the value.
            rotate(START + fraction * SWEEP + 90f, c) {
                drawLine(
                    Palette.Engrave,
                    Offset(c.x, c.y - cap + 3.dp.toPx()),
                    Offset(c.x, c.y - cap * 0.38f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(Palette.Led, 2.2.dp.toPx(), Offset(c.x, c.y - cap + 3.dp.toPx()))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clearAndSetSemantics { }) {
            LcdWindow {
                LcdDigits(display(valueOf(index)), fontSize = 15.sp)
            }
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                Text(unit, fontFamily = BodyCapsFamily, fontSize = 9.sp, letterSpacing = 0.06.em, color = Palette.EngraveMid)
            }
        }
        Spacer(Modifier.height(8.dp))
        Rocker(
            onDecrease = { stepTo(currentIndex - 1) },
            onIncrease = { stepTo(currentIndex + 1) },
            canDecrease = enabled && index > 0,
            canIncrease = enabled && index < steps,
            decreaseLabel = decreaseLabel,
            increaseLabel = increaseLabel,
        )
    }
}

/**
 * The − | + rocker under a knob: one key split in two halves. Each half is 48 dp wide.
 * Holding a half repeats the step after a short pause.
 */
@Composable
fun Rocker(
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .height(42.dp)
            .raisedKey(false, shape),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RockerHalf("−", decreaseLabel, canDecrease, onDecrease)
        Canvas(Modifier.size(1.dp, 24.dp).clearAndSetSemantics { }) { drawRect(Palette.AluShadow) }
        RockerHalf("+", increaseLabel, canIncrease, onIncrease)
    }
}

@Composable
private fun RockerHalf(symbol: String, description: String, enabled: Boolean, onStep: () -> Unit) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    val isEnabled by rememberUpdatedState(enabled)
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(width = 48.dp, height = 42.dp)
            .pressScale(interaction, 0.92f)
            .semantics {
                role = Role.Button
                contentDescription = description
                if (!enabled) disabled()
                onClick(label = description) {
                    if (isEnabled) step()
                    isEnabled
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!isEnabled) return@awaitEachGesture
                    val press = PressInteraction.Press(down.position)
                    interaction.tryEmit(press)
                    step()
                    // Hold to repeat: first repeat after 420 ms, then every 90 ms.
                    val repeater: Job = scope.launch {
                        delay(420)
                        while (isEnabled) {
                            step()
                            delay(90)
                        }
                    }
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    repeater.cancel()
                    interaction.tryEmit(PressInteraction.Release(press))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            fontFamily = BodyCapsFamily,
            fontSize = 18.sp,
            color = if (enabled) Palette.Engrave else Palette.EngraveLow,
            textAlign = TextAlign.Center,
        )
    }
}
