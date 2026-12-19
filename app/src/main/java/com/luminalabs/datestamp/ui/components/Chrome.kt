package com.luminalabs.datestamp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.data.TextFit
import com.luminalabs.datestamp.ui.theme.BodyCapsFamily
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import kotlin.math.roundToInt

// ---- Top bar ------------------------------------------------------------------------------

/**
 * The top of the camera body: the model name engraved wide, a small line under it, and
 * the keys on the right. [leading] is the round back key on inner screens.
 */
@Composable
fun BodyTopBar(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = if (leading == null) 20.dp else 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            FitTitle(title.uppercase())
            if (sub != null) {
                // Two lines at most: on a narrow phone with large text the line wraps
                // instead of losing its end ("SAVED TO PICTURES / DATE...").
                Text(
                    text = sub,
                    style = EngravedLabel.copy(fontSize = 9.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions,
        )
    }
}

/**
 * The engraved model name, on one line. When the full name does not fit (a narrow phone,
 * a large font size), it steps down in size until it does, rather than being cut short;
 * only below [TITLE_MIN_SP] does it end with an ellipsis.
 */
@Composable
private fun FitTitle(text: String) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = constraints.maxWidth
        val size = remember(text, available, density, measurer) {
            TextFit.largestFitting(available, TITLE_MAX_SP, TITLE_MIN_SP, TITLE_STEP_SP) { candidate ->
                measurer.measure(
                    text = text,
                    style = titleStyle(candidate),
                    softWrap = false,
                    maxLines = 1,
                    density = density,
                ).size.width
            }
        }
        Text(
            text = text,
            style = titleStyle(size),
            color = Palette.Engrave,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
    }
}

private fun titleStyle(size: Float) = TextStyle(
    fontFamily = BodyCapsFamily,
    fontSize = size.sp,
    letterSpacing = 0.16.em,
)

private const val TITLE_MAX_SP = 17f
private const val TITLE_MIN_SP = 11f
private const val TITLE_STEP_SP = 0.5f

// ---- Dock ---------------------------------------------------------------------------------

/**
 * The strip at the bottom of the body that holds a screen's main buttons, set off by an
 * engraved line. Sits above the navigation bar.
 */
@Composable
fun Dock(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        EngravedRule(Modifier.fillMaxWidth())
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

// ---- Snackbar -----------------------------------------------------------------------------

/** Messages as a small dark screen on the body: white text, an orange action key. */
@Composable
fun CameraSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data -> CameraSnackbar(data) }
}

@Composable
private fun CameraSnackbar(data: SnackbarData) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .background(Brush.verticalGradient(listOf(Palette.BezelHi, Palette.BezelMid)), shape)
            .border(1.dp, Palette.BezelRim, shape)
            .heightIn(min = 52.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = data.visuals.message,
            fontFamily = UiFamily,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            color = Palette.Osd,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        )
        val action = data.visuals.actionLabel
        if (action != null) {
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = data::performAction)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    action.uppercase(),
                    fontFamily = BodyCapsFamily,
                    fontSize = 11.sp,
                    letterSpacing = 0.1.em,
                    color = Palette.Led,
                )
            }
        }
        if (data.visuals.withDismissAction) {
            val close = stringResource(R.string.cd_dismiss)
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(onClickLabel = close, onClick = data::dismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = close, tint = Palette.OsdMid, modifier = Modifier.size(18.dp))
            }
        } else if (action == null) {
            Spacer(Modifier.width(12.dp))
        }
    }
}

// ---- Dialog -------------------------------------------------------------------------------

/**
 * A small aluminium panel over the screen. The confirm key is the gloss button unless the
 * action removes something ([danger]), which gets a plain key with red text instead, so a
 * destructive action never looks like the main thing to do.
 */
@Composable
fun AluDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    danger: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(24.dp, shape)
                .brushedAlu(shape)
                .border(1.dp, Palette.AluEdge, shape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                text = title,
                fontFamily = UiFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                color = Palette.Engrave,
                modifier = Modifier.semantics { heading() },
            )
            if (body != null) {
                Spacer(Modifier.height(8.dp))
                HelpText(body)
            }
            if (content != null) {
                Spacer(Modifier.height(16.dp))
                content()
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                AluButton(onClick = onDismissRequest, modifier = Modifier.weight(1f)) { KeyLabel(dismissLabel) }
                if (danger) {
                    AluButton(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.weight(1f)) {
                        KeyLabel(confirmLabel, color = Palette.Problem)
                    }
                } else {
                    GlossButton(
                        title = confirmLabel,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        minHeight = 52.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ---- Sheet --------------------------------------------------------------------------------

/**
 * A bottom sheet made of the same aluminium as the body, with an engraved grip at the top.
 *
 * The sheet handles the status bar itself. When the sheet rises under the status bar (a
 * tall list at full height, or a drag past the top), the grip and the title move down by
 * exactly the part of the status bar that covers them, and the aluminium still fills the
 * strip behind the clock. Lower down they get no gap. The bottom inset is left to the
 * content: each sheet pads its own scroll area or buttons above the navigation bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AluSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val statusBar = WindowInsets.statusBars
    // Where the sheet's top edge is in the window, updated as it opens and as it is dragged.
    // Read only during layout, so a drag moves the grip without recomposing the content.
    val sheetTop = remember { mutableIntStateOf(Int.MAX_VALUE) }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shape,
        containerColor = Palette.AluMid,
        contentColor = Palette.Engrave,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sheetTop.intValue = it.positionInWindow().y.roundToInt() }
                .brushedAlu(shape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clearStatusBar { (statusBar.getTop(this) - sheetTop.intValue).coerceIn(0, statusBar.getTop(this)) }
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(2) { EngravedRule(Modifier.width(44.dp)) }
                }
            }
            content()
        }
    }
}

/**
 * Adds [overlap] pixels of space above the element. The value is read during layout, so a
 * change (the sheet moving under the status bar) only re-lays out, never recomposes.
 */
private fun Modifier.clearStatusBar(overlap: Density.() -> Int): Modifier = layout { measurable, constraints ->
    val top = overlap()
    val placeable = measurable.measure(constraints.offset(vertical = -top))
    layout(placeable.width, placeable.height + top) { placeable.place(0, top) }
}

// ---- Block bar ----------------------------------------------------------------------------

/**
 * A progress bar made of LED blocks, like a camera's write or battery meter. The block
 * that is filling glows part way, so slow progress still visibly moves.
 */
@Composable
fun BlockBar(
    progress: Float,
    modifier: Modifier = Modifier,
    blocks: Int = 24,
    color: Color = Palette.Led,
) {
    val shown by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(Motion.SCREEN, easing = Motion.EaseOut),
        label = "block-bar",
    )
    Canvas(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clearAndSetSemantics { },
    ) {
        val gap = 2.dp.toPx()
        val w = (size.width - gap * (blocks - 1)) / blocks
        val filled = shown * blocks
        for (i in 0 until blocks) {
            val x = i * (w + gap)
            val amount = (filled - i).coerceIn(0f, 1f)
            drawRect(Palette.LedDim.copy(alpha = 0.55f), Offset(x, 0f), Size(w, size.height))
            if (amount > 0f) drawRect(color.copy(alpha = 0.25f + 0.75f * amount), Offset(x, 0f), Size(w, size.height))
        }
    }
}
