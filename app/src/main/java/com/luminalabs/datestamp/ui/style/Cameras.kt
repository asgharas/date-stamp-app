package com.luminalabs.datestamp.ui.style

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.components.LedDot
import com.luminalabs.datestamp.ui.components.ProChip
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.components.raisedKey
import com.luminalabs.datestamp.ui.components.rememberDetent
import com.luminalabs.datestamp.ui.theme.BodyCapsFamily
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily

/*
 * Each look is presented as the camera that would have printed it: a small compact
 * camera in its own body colour, with a made-up model name. Picking a look reads as
 * picking a camera, which is the idea of the whole app. Names are invented; none is a
 * real product or brand.
 */

/** A camera body finish: top light, middle and bottom shade, and the badge text colour. */
enum class Body(val top: Long, val mid: Long, val bottom: Long, val text: Long) {
    SILVER(0xFFF3F4F6, 0xFFC3C8CE, 0xFFA7ADB4, 0xFF3B4046),
    GOLD(0xFFF4E9D6, 0xFFD6C19D, 0xFFB9A27C, 0xFF4A3D26),
    GRAPHITE(0xFF5B6067, 0xFF33363B, 0xFF1E2023, 0xFFD9DDE1),
    PINK(0xFFFFD9E6, 0xFFF2A6C1, 0xFFD9809F, 0xFF5A2236),
    BLUE(0xFFCFE1FF, 0xFF7FA6E6, 0xFF5679C2, 0xFF13284F),
    WHITE(0xFFFFFFFF, 0xFFECEAE4, 0xFFD4D1C8, 0xFF3B3A36),
    BLACK(0xFF3A3C40, 0xFF141517, 0xFF050506, 0xFFCFD3D7),
    ICE(0xFFEEF4F7, 0xFFC2D2DB, 0xFF9DB1BD, 0xFF21323C),
    YELLOW(0xFFFFF2A8, 0xFFF2D24A, 0xFFD8B322, 0xFF4A3B06),
}

/** The camera that stands for a look. [badge] is the short model text on the body. */
data class CameraModel(
    @StringRes val name: Int,
    @StringRes val blurb: Int,
    val body: Body,
    val badge: String,
    val rainbow: Boolean = false,
)

fun cameraOf(look: StampLook?): CameraModel = when (look) {
    StampLook.CLASSIC -> CameraModel(R.string.cam_classic, R.string.cam_classic_blurb, Body.SILVER, "98")
    StampLook.RED -> CameraModel(R.string.cam_red, R.string.cam_red_blurb, Body.GRAPHITE, "RS")
    StampLook.AMBER -> CameraModel(R.string.cam_amber, R.string.cam_amber_blurb, Body.GOLD, "ZM")
    StampLook.ROUND -> CameraModel(R.string.cam_round, R.string.cam_round_blurb, Body.WHITE, "APS")
    StampLook.ALPHA -> CameraModel(R.string.cam_alpha, R.string.cam_alpha_blurb, Body.ICE, "14")
    StampLook.DIGICAM -> CameraModel(R.string.cam_digicam, R.string.cam_digicam_blurb, Body.SILVER, "CCD")
    StampLook.TYPED -> CameraModel(R.string.cam_typed, R.string.cam_typed_blurb, Body.GOLD, "LT")
    StampLook.HAND -> CameraModel(R.string.cam_hand, R.string.cam_hand_blurb, Body.WHITE, "HN")
    StampLook.SERIF -> CameraModel(R.string.cam_serif, R.string.cam_serif_blurb, Body.GRAPHITE, "CP")
    StampLook.BLOOM -> CameraModel(R.string.cam_bloom, R.string.cam_bloom_blurb, Body.PINK, "400")
    StampLook.NEGATIVE -> CameraModel(R.string.cam_negative, R.string.cam_negative_blurb, Body.BLACK, "35")
    StampLook.PRINT -> CameraModel(R.string.cam_print, R.string.cam_print_blurb, Body.WHITE, "LP")
    StampLook.INSTANT -> CameraModel(R.string.cam_instant, R.string.cam_instant_blurb, Body.WHITE, "10", rainbow = true)
    StampLook.GREEN -> CameraModel(R.string.cam_green, R.string.cam_green_blurb, Body.BLACK, "NM")
    StampLook.DIGITAL -> CameraModel(R.string.cam_digital, R.string.cam_digital_blurb, Body.ICE, "T7")
    StampLook.PIXEL -> CameraModel(R.string.cam_pixel, R.string.cam_pixel_blurb, Body.YELLOW, "1.3")
    StampLook.POSTER -> CameraModel(R.string.cam_poster, R.string.cam_poster_blurb, Body.BLUE, "V")
    StampLook.WORN -> CameraModel(R.string.cam_worn, R.string.cam_worn_blurb, Body.GOLD, "WT")
    StampLook.SCRIPT -> CameraModel(R.string.cam_script, R.string.cam_script_blurb, Body.PINK, "S")
    null -> CameraModel(R.string.cam_custom, R.string.cam_custom_blurb, Body.GRAPHITE, "MIX")
}

private val Rainbow = listOf(Color(0xFFE23B2E), Color(0xFFF28C28), Color(0xFFF6C445), Color(0xFF4FAE5A), Color(0xFF2F7DD1))

/**
 * A compact camera seen from the front: body, shutter key, flash window, lens and the
 * model badge. Drawn, not an image, so every body colour costs nothing. Decorative.
 */
@Composable
fun MiniCamera(model: CameraModel, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val badgeColor = Color(model.body.text)
    Canvas(modifier.aspectRatio(1.55f).clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        val shutterH = h * 0.07f
        val bodyTop = shutterH
        val bodyH = h - bodyTop
        val radius = bodyH * 0.16f

        // Shutter key on the top plate, right side.
        val shutterW = w * 0.2f
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFFFAFBFC), Color(0xFF9AA0A6))),
            topLeft = Offset(w - w * 0.18f - shutterW, 0f),
            size = Size(shutterW, shutterH + radius * 0.4f),
            cornerRadius = CornerRadius(shutterH * 0.6f),
        )

        // Body.
        drawRoundRect(
            Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(0f, bodyTop + 2.dp.toPx()),
            size = Size(w, bodyH),
            cornerRadius = CornerRadius(radius),
        )
        drawRoundRect(
            Brush.verticalGradient(
                0f to Color(model.body.top),
                0.45f to Color(model.body.mid),
                1f to Color(model.body.bottom),
                startY = bodyTop,
                endY = h,
            ),
            topLeft = Offset(0f, bodyTop),
            size = Size(w, bodyH),
            cornerRadius = CornerRadius(radius),
        )
        // Lit top edge.
        drawLine(
            Color.White.copy(alpha = 0.7f),
            Offset(radius, bodyTop + 1.dp.toPx()),
            Offset(w - radius, bodyTop + 1.dp.toPx()),
            1.dp.toPx(),
        )

        if (model.rainbow) {
            val stripe = bodyH * 0.06f
            val y = bodyTop + bodyH * 0.62f
            val left = w * 0.06f
            val each = (w * 0.32f) / Rainbow.size
            Rainbow.forEachIndexed { i, c ->
                drawRect(c, topLeft = Offset(left + each * i, y), size = Size(each, stripe))
            }
        }

        // Flash window.
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.White, Color(0xFFD9DDE2), Color(0xFFB8BEC5))),
            topLeft = Offset(w * 0.10f, bodyTop + bodyH * 0.18f),
            size = Size(w * 0.22f, bodyH * 0.20f),
            cornerRadius = CornerRadius(bodyH * 0.04f),
        )
        drawRoundRect(
            Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.10f, bodyTop + bodyH * 0.18f),
            size = Size(w * 0.22f, bodyH * 0.20f),
            cornerRadius = CornerRadius(bodyH * 0.04f),
            style = Stroke(1f),
        )

        // Lens: ring, dark glass with a blue cast, one highlight.
        val lensR = bodyH * 0.30f
        val lc = Offset(w - w * 0.10f - lensR, bodyTop + bodyH * 0.56f)
        drawCircle(Color(0xFF7D838A), lensR + 2.5.dp.toPx(), lc)
        drawCircle(Color(0xFFEEF0F2), lensR + 1.2.dp.toPx(), lc, style = Stroke(2.dp.toPx()))
        drawCircle(
            Brush.radialGradient(
                0f to Color(0xFF5D7EA8),
                0.35f to Color(0xFF1B2233),
                0.7f to Color(0xFF05070B),
                center = lc - Offset(lensR * 0.2f, lensR * 0.2f),
                radius = lensR * 1.2f,
            ),
            lensR,
            lc,
        )
        drawCircle(Color.White.copy(alpha = 0.75f), lensR * 0.14f, lc - Offset(lensR * 0.38f, lensR * 0.38f))

        // Badge: model text, bottom left.
        val label = measurer.measure(
            model.badge,
            TextStyle(fontFamily = BodyCapsFamily, fontSize = (bodyH * 0.12f).toSp(), letterSpacing = 0.08.em, color = badgeColor),
        )
        drawText(label, topLeft = Offset(w * 0.08f, h - bodyH * 0.12f - label.size.height))
    }
}

/**
 * One camera on the shelf: the camera, a strip showing its date as it prints, the name
 * and one line on what it does. Chosen, the card turns dark with a blue LED, like a
 * selected item on a camera screen.
 */
@Composable
fun CameraCard(
    look: StampLook?,
    settings: StampSettings,
    selected: Boolean,
    showPro: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = cameraOf(look)
    val name = stringResource(model.name)
    val blurb = stringResource(model.blurb)
    val proText = stringResource(R.string.cd_pro_part)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val detent = rememberDetent()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .pressScale(interaction)
            .then(
                if (selected) {
                    Modifier
                        .background(Brush.verticalGradient(listOf(Palette.BezelHi, Palette.BezelLo)), shape)
                        .border(1.dp, Palette.SelectHi, shape)
                } else {
                    Modifier.raisedKey(pressed, shape)
                },
            )
            .clip(shape)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton) {
                if (!selected) detent()
                onClick()
            }
            .semantics(mergeDescendants = true) {
                contentDescription = if (showPro && look?.pro == true) "$name, $blurb, $proText" else "$name, $blurb"
            }
            .padding(10.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            MiniCamera(model, Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp))
            if (showPro && look?.pro == true) ProChip(Modifier.align(Alignment.TopStart))
        }
        Spacer(Modifier.height(8.dp))
        // How the date prints with this camera.
        Box(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A2724), Color(0xFF141210)))),
            contentAlignment = Alignment.Center,
        ) {
            StampSample(settings, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                fontFamily = BodyCapsFamily,
                fontSize = 10.5.sp,
                letterSpacing = 0.08.em,
                color = if (selected) Palette.Osd else Palette.Engrave,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Spacer(Modifier.width(4.dp))
                LedDot(Palette.BlueLed, lit = true, size = 6.dp)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            blurb,
            fontFamily = UiFamily,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            color = if (selected) Palette.OsdMid else Palette.EngraveMid,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
