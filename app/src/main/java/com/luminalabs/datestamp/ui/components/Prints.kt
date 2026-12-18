package com.luminalabs.datestamp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The two scenes the empty state's prints show. Drawn, so no photo assets ship. */
enum class Scene { SUNSET, SEA }

/**
 * A lab print lying on the lightbox: white border, a drawn photo, and (on the front print)
 * today's date burned into the corner. The empty state's hero: the product in one glance.
 */
@Composable
fun Print(
    scene: Scene,
    modifier: Modifier = Modifier,
    width: Dp = 168.dp,
    stamp: String? = null,
    stampAlpha: Float = 1f,
) {
    Box(
        modifier
            .width(width)
            .shadow(elevation = 6.dp, shape = RectangleShape, clip = false)
            .background(Palette.PrintWhite)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 24.dp)
            .clearAndSetSemantics { },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawScene(scene) }
            if (stamp != null) {
                LedDateText(
                    text = stamp,
                    fontSize = 11.sp,
                    ghost = false,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 7.dp)
                        .alpha(stampAlpha),
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawScene(scene: Scene) {
    val w = size.width
    val h = size.height
    when (scene) {
        Scene.SUNSET -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFF6C27A), Color(0xFFE98A5C), Color(0xFFB4564A))))
            drawCircle(Color(0xFFFFF1CF), radius = w * 0.13f, center = Offset(w * 0.62f, h * 0.46f))
            val far = Path().apply {
                moveTo(0f, h * 0.62f)
                cubicTo(w * 0.25f, h * 0.52f, w * 0.45f, h * 0.66f, w * 0.7f, h * 0.56f)
                cubicTo(w * 0.85f, h * 0.5f, w * 0.95f, h * 0.58f, w, h * 0.57f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(far, Color(0xFF7A4A45))
            val near = Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.3f, h * 0.68f, w * 0.6f, h * 0.84f, w, h * 0.72f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(near, Color(0xFF3F2A2A))
        }
        Scene.SEA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9CC7D6), Color(0xFFD8E6DF))), size = size.copy(height = h * 0.55f))
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF3F7F93), Color(0xFF2B5A6B)), startY = h * 0.55f, endY = h * 0.8f),
                topLeft = Offset(0f, h * 0.55f),
                size = size.copy(height = h * 0.25f),
            )
            drawRect(Color(0xFFE8D7B6), topLeft = Offset(0f, h * 0.8f), size = size.copy(height = h * 0.2f))
            drawCircle(Color(0xFFFDF6E3), radius = w * 0.08f, center = Offset(w * 0.28f, h * 0.24f))
        }
    }
}

/**
 * Two prints dropped on the table, the front one stamped. Plays once: the back print
 * settles, the front one lands 70 ms later, then its date burns in. First-run only
 * (the empty state), so it may take its time; nothing waits on it.
 */
@Composable
fun PrintStack(stamp: String, modifier: Modifier = Modifier) {
    val back = remember { Animatable(0f) }
    val front = remember { Animatable(0f) }
    val burn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { back.animateTo(1f, tween(420, easing = Motion.EaseOut)) }
        delay(70)
        launch { front.animateTo(1f, tween(420, easing = Motion.EaseOut)) }
        delay(330)
        burn.animateTo(1f, tween(260, easing = Motion.EaseOut))
    }
    Box(modifier.height(250.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Print(
            scene = Scene.SEA,
            width = 150.dp,
            modifier = Modifier
                .graphicsLayer {
                    alpha = back.value
                    rotationZ = -9f + 3f * back.value
                    translationX = -46.dp.toPx()
                    translationY = (1f - back.value) * 10.dp.toPx() - 8.dp.toPx()
                },
        )
        Print(
            scene = Scene.SUNSET,
            width = 164.dp,
            stamp = stamp,
            stampAlpha = burn.value,
            modifier = Modifier
                .graphicsLayer {
                    alpha = front.value
                    rotationZ = 7f - 3f * front.value
                    translationX = 40.dp.toPx()
                    translationY = (1f - front.value) * 14.dp.toPx() + 10.dp.toPx()
                    val s = 0.96f + 0.04f * front.value
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

