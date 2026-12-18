package com.luminalabs.datestamp.ui.pick

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.ext.SdkExtensions
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.data.LedDate
import com.luminalabs.datestamp.data.Selection
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.CameraBack
import com.luminalabs.datestamp.ui.components.FilmCell
import com.luminalabs.datestamp.ui.components.LcdCounter
import com.luminalabs.datestamp.ui.components.LedDateText
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.components.PrintStack
import com.luminalabs.datestamp.ui.components.paperGrain
import com.luminalabs.datestamp.ui.components.rememberGrain
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Screen 1, the light table: build the batch. Photos come from the system photo picker
 * (no storage permission) or another app's share sheet, and are laid out as a contact
 * sheet: film strips with the date that will be stamped already burned into each frame,
 * so estimated or missing dates show before any work is done.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickScreen(
    viewModel: PickViewModel,
    menu: MenuActions,
    onNext: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val grain = rememberGrain()

    var detailKey by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val openPicker = rememberPhotoPicker(remaining = state.remaining, onPicked = viewModel::addFromPicker)
    val pick: () -> Unit = {
        if (state.isFull) {
            scope.launch {
                snackbar.showSnackbar(context.getString(R.string.msg_limit_reached, Selection.MAX_PHOTOS))
            }
        } else {
            openPicker()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            // One message at a time; a newer one replaces any still showing.
            snackbar.currentSnackbarData?.dismiss()
            when (event) {
                is PickEvent.Added -> addedMessage(context, event)?.let {
                    launch { snackbar.showSnackbar(it, withDismissAction = true) }
                }
                PickEvent.BatchFull -> launch {
                    snackbar.showSnackbar(context.getString(R.string.msg_limit_reached, Selection.MAX_PHOTOS))
                }
                is PickEvent.SkippedNonImages -> launch {
                    snackbar.showSnackbar(context.getString(R.string.msg_not_images))
                }
                is PickEvent.Removed -> launch {
                    var undone = false
                    try {
                        val result = snackbar.showSnackbar(
                            message = context.getString(R.string.msg_removed),
                            actionLabel = context.getString(R.string.msg_undo),
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            undone = true
                            viewModel.undoRemove(event.photo, event.index)
                        }
                    } finally {
                        // Also runs if the screen goes away (rotation) while the undo is showing.
                        if (!undone) viewModel.finalizeRemove(event.photo)
                    }
                }
            }
        }
    }

    val stampable = state.photos.count { it.date !is DateState.Unreadable }
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Paper)
            .paperGrain(grain),
    ) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                count = state.count,
                full = state.isFull,
                onClear = { confirmClear = true },
                menu = menu,
            )
            // Empty and filled are two different rooms: crossfade, no slide.
            AnimatedContent(
                targetState = state.photos.isEmpty(),
                transitionSpec = {
                    fadeIn(tween(Motion.SMALL, easing = Motion.EaseOut)) togetherWith
                        fadeOut(tween(Motion.PRESS, easing = Motion.EaseOut))
                },
                label = "pick-body",
                modifier = Modifier.weight(1f),
            ) { empty ->
                if (empty) {
                    EmptyState(onPick = pick)
                } else {
                    ContactSheet(
                        state = state,
                        onOpen = { detailKey = it.key },
                        onRemove = { viewModel.remove(it.key) },
                    )
                }
            }
            if (state.photos.isNotEmpty()) {
                CameraBack {
                    LcdCounter(
                        value = state.count,
                        label = stringResource(R.string.pick_lcd_label),
                        description = stringResource(R.string.cd_frames, state.count),
                    )
                    PlateButton(
                        onClick = pick,
                        enabled = !state.isFull,
                        container = Palette.FilmRaised,
                        content = Palette.OnFilm,
                        outline = Palette.FilmLine,
                        padding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_add_more), style = MaterialTheme.typography.labelLarge)
                    }
                    PlateButton(
                        onClick = onNext,
                        enabled = state.readingCount == 0 && stampable > 0,
                        container = Palette.Paper,
                        content = Palette.Ink,
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Text(stringResource(R.string.action_next), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, Modifier.size(18.dp))
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.photos.isEmpty()) 16.dp else 96.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Palette.Ink,
                contentColor = Palette.Paper,
                actionColor = Palette.Led,
                dismissActionContentColor = Palette.OnFilmMid,
                shape = MaterialTheme.shapes.small,
            )
        }
    }

    val detail = state.photos.firstOrNull { it.key == detailKey }
    LaunchedEffect(detail == null) { if (detail == null) detailKey = null }
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailKey = null },
            sheetState = sheetState,
            containerColor = Palette.PaperDeep,
            contentColor = Palette.Ink,
        ) {
            PhotoDetail(
                photo = detail,
                frameNumber = state.photos.indexOf(detail) + 1,
                onRemove = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        detailKey = null
                        viewModel.remove(detail.key)
                    }
                },
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_title), fontFamily = SerifFamily, fontSize = 26.sp) },
            text = { Text(stringResource(R.string.clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clear()
                }) { Text(stringResource(R.string.clear_confirm), color = Palette.Problem) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel), color = Palette.Ink) }
            },
            containerColor = Palette.PrintWhite,
            titleContentColor = Palette.Ink,
            textContentColor = Palette.InkMid,
        )
    }
}

@Composable
private fun TopBar(count: Int, full: Boolean, onClear: () -> Unit, menu: MenuActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 2.dp)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontFamily = SerifFamily,
            fontStyle = FontStyle.Italic,
            fontSize = 28.sp,
            color = Palette.Ink,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (count > 0) {
            Text(
                text = stringResource(R.string.selection_count, count, Selection.MAX_PHOTOS),
                style = LabelMono,
                color = if (full) Palette.Problem else Palette.InkMid,
            )
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.action_clear), color = Palette.Ink)
            }
        }
        AppMenu(menu)
    }
}

/** Only says something when the result is not obvious from the grid itself. */
private fun addedMessage(context: Context, event: PickEvent.Added): String? {
    val res = context.resources
    val parts = buildList {
        if (event.overLimit > 0) {
            add(res.getQuantityString(R.plurals.msg_over_limit, event.overLimit, event.overLimit, Selection.MAX_PHOTOS))
        }
        if (event.duplicates > 0) {
            add(res.getQuantityString(R.plurals.msg_duplicates, event.duplicates, event.duplicates))
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

/**
 * Opens the system photo picker for at most [remaining] photos.
 *
 * - Android 13+ (and 11–12 with the picker module update) uses the system picker, which
 *   refuses a limit above [MediaStore.getPickImagesMaxLimit], so the request is capped.
 * - Older phones get Google Play's back-ported picker (declared in the manifest) or the
 *   document picker; the document picker ignores the limit, and [Selection] caps it.
 * - A limit of 1 needs the single-photo contract: the multiple one requires at least 2.
 */
@Composable
private fun rememberPhotoPicker(remaining: Int, onPicked: (List<Uri>) -> Unit): () -> Unit {
    val limit = remember(remaining) { minOf(remaining, systemPickLimit()) }
    val multiContract = remember(limit) { PickMultipleVisualMedia(maxItems = limit.coerceAtLeast(2)) }
    val multi = rememberLauncherForActivityResult(multiContract) { onPicked(it) }
    val single = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let { onPicked(listOf(it)) } }
    val request = remember { PickVisualMediaRequest(PickVisualMedia.ImageOnly) }
    return {
        when {
            limit <= 0 -> Unit
            limit == 1 -> single.launch(request)
            else -> multi.launch(request)
        }
    }
}

@SuppressLint("NewApi") // Guarded by the SDK and extension checks.
private fun systemPickLimit(): Int {
    val hasSystemPicker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.R) >= 2)
    return if (hasSystemPicker) MediaStore.getPickImagesMaxLimit() else Int.MAX_VALUE
}

/**
 * First run. Two prints drop onto the light table and today's date burns into the front
 * one: the whole product in one picture, before a word is read.
 */
@Composable
private fun EmptyState(onPick: () -> Unit) {
    val today = remember { LedDate.classic(LocalDateTime.now()) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewport)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                PrintStack(stamp = today)
                Spacer(Modifier.height(28.dp))
                Text(stringResource(R.string.empty_kicker), style = LabelMono, color = Palette.EdgePrint)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.empty_title),
                    fontFamily = SerifFamily,
                    fontSize = 36.sp,
                    lineHeight = 38.sp,
                    color = Palette.Ink,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .semantics { heading() },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.empty_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.InkMid,
                    modifier = Modifier.widthIn(max = 420.dp),
                )
                Spacer(Modifier.height(24.dp))
                PlateButton(onClick = onPick, modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.empty_action), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(24.dp))
                Promise(stringResource(R.string.empty_promise_limit))
                Promise(stringResource(R.string.empty_promise_offline))
                Promise(stringResource(R.string.empty_promise_originals))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.empty_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.InkLow,
                )
            }
        }
    }
}

/** A line of the lab's small print: an orange tick mark, then the promise. */
@Composable
private fun Promise(text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 10.dp, height = 2.dp)
                .background(Palette.EdgePrint),
        )
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Palette.InkMid)
    }
}

/** "36 FRAMES · 2 ESTIMATED · 1 NO DATE", in the lab's monospace, with problems in colour. */
@Composable
private fun Summary(state: PickUiState, modifier: Modifier = Modifier) {
    if (state.readingCount > 0) {
        Column(modifier) {
            Text(
                text = stringResource(R.string.summary_reading_caps, state.count - state.readingCount, state.count),
                style = LabelMono,
                color = Palette.InkMid,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (state.count - state.readingCount).toFloat() / state.count },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Palette.EdgePrint,
                trackColor = Palette.PaperEdge,
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
        }
        return
    }
    val frames = stringResource(R.string.summary_frames, state.count)
    val estimated = stringResource(R.string.summary_est, state.estimatedCount)
    val missing = stringResource(R.string.summary_no_date, state.missingCount)
    val unreadable = stringResource(R.string.summary_cant_open, state.unreadableCount)
    val allCamera = stringResource(R.string.summary_camera)
    // The plural form is what a screen reader reads; the caps line is for the eye.
    val spoken = buildList {
        add(pluralStringResource(R.plurals.summary_photos, state.count, state.count))
        if (state.estimatedCount > 0) add(pluralStringResource(R.plurals.summary_estimated, state.estimatedCount, state.estimatedCount))
        if (state.missingCount > 0) add(pluralStringResource(R.plurals.summary_missing, state.missingCount, state.missingCount))
        if (state.unreadableCount > 0) add(pluralStringResource(R.plurals.summary_unreadable, state.unreadableCount, state.unreadableCount))
    }.joinToString(". ")
    val text = buildAnnotatedString {
        append(frames)
        val clean = state.estimatedCount == 0 && state.missingCount == 0 && state.unreadableCount == 0
        if (clean) {
            append(SEPARATOR)
            append(allCamera)
        }
        if (state.estimatedCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.Estimate)) { append(estimated) }
        }
        if (state.missingCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.Problem)) { append(missing) }
        }
        if (state.unreadableCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.Problem)) { append(unreadable) }
        }
    }
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = spoken },
        style = LabelMono,
        color = Palette.InkMid,
    )
}

private const val SEPARATOR = " · "

/**
 * The contact sheet: rows of frames sitting edge to edge so each row reads as one strip
 * of film, rows spaced like strips laid on the table.
 */
@Composable
private fun ContactSheet(
    state: PickUiState,
    onOpen: (PickedPhoto) -> Unit,
    onRemove: (PickedPhoto) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = (maxWidth / 124.dp).toInt().coerceAtLeast(3)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "summary", contentType = "summary") {
                Summary(state, Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp))
            }
            itemsIndexed(state.photos, key = { _, p -> p.key }, contentType = { _, _ -> "frame" }) { index, photo ->
                PhotoFrame(
                    photo = photo,
                    frameNumber = index + 1,
                    onOpen = { onOpen(photo) },
                    onRemove = { onRemove(photo) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(Motion.SMALL, easing = Motion.EaseOut),
                        placementSpec = tween(Motion.SCREEN, easing = Motion.EaseInOut),
                        fadeOutSpec = tween(Motion.PRESS, easing = Motion.EaseOut),
                    ),
                )
            }
        }
    }
}

@Composable
private fun PhotoFrame(
    photo: PickedPhoto,
    frameNumber: Int,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val description = tileDescription(context, photo.date)
    val openLabel = stringResource(R.string.cd_open_details)
    val (note, noteColor) = when (val d = photo.date) {
        is DateState.Found -> if (d.date.source.isEstimate) stringResource(R.string.edge_est) to Palette.EstimateLed else null to Palette.EdgePrint
        DateState.Missing -> stringResource(R.string.edge_no_date) to Palette.ProblemLed
        DateState.Unreadable -> stringResource(R.string.edge_cant_open) to Palette.ProblemLed
        DateState.Reading -> null to Palette.EdgePrint
    }
    FilmCell(frameNumber = frameNumber, edgeNote = note, edgeNoteColor = noteColor, modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .background(Palette.FilmRaised)
                .clickable(onClickLabel = openLabel, onClick = onOpen)
                .semantics { contentDescription = description },
        ) {
            AsyncImage(
                // "Developing": the frame fades up from the film base as it decodes.
                model = remember(photo.uri) {
                    ImageRequest.Builder(context).data(photo.uri).crossfade(220).size(480).build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (photo.date is DateState.Unreadable) {
                Icon(
                    Icons.Outlined.BrokenImage,
                    contentDescription = null,
                    tint = Palette.OnFilmLow,
                    modifier = Modifier.align(Alignment.Center).size(26.dp),
                )
            }
            // Darkens the corner so the LED reads on bright skies and white walls.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))),
            )
            Crossfade(
                targetState = photo.date,
                animationSpec = tween(Motion.SMALL, easing = Motion.EaseOut),
                label = "frame-date",
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 5.dp),
            ) { date -> DateBadge(date, fontSize = 10.sp) }
            RemoveChip(onRemove, Modifier.align(Alignment.TopEnd))
        }
    }
}

/** 48 dp touch target, 22 dp visible disc: small on the frame, easy to hit. */
@Composable
private fun RemoveChip(onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.cd_remove_photo)
    Box(
        modifier
            .size(40.dp)
            .clickable(onClickLabel = label, onClick = onRemove)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .background(Palette.Film.copy(alpha = 0.72f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = Palette.OnFilm, modifier = Modifier.size(14.dp))
        }
    }
}

/**
 * The stamp preview. Colour says how far to trust the date: LED orange = from the camera,
 * amber = estimated, red dashes = none. The edge print repeats it in words ("EST").
 */
@Composable
private fun DateBadge(date: DateState, fontSize: TextUnit, onPaper: Boolean = false) {
    when (date) {
        DateState.Reading -> LedDateText(LedDate.UNKNOWN, fontSize = fontSize, lit = false, tick = false)
        DateState.Missing, DateState.Unreadable -> LedDateText(
            LedDate.UNKNOWN,
            fontSize = fontSize,
            color = if (onPaper) Palette.Problem else Palette.ProblemLed,
            tick = false,
            glow = false,
        )
        is DateState.Found -> {
            val estimate = date.date.source.isEstimate
            LedDateText(
                text = LedDate.classic(date.date.local),
                fontSize = fontSize,
                color = if (estimate) Palette.EstimateLed else Palette.Led,
            )
        }
    }
}

private fun tileDescription(context: Context, date: DateState): String = when (date) {
    DateState.Reading -> context.getString(R.string.cd_photo_reading)
    DateState.Missing -> context.getString(R.string.cd_photo_no_date)
    DateState.Unreadable -> context.getString(R.string.cd_photo_unreadable)
    is DateState.Found -> {
        val label = DateLabels.short(context, date.date.local)
        if (date.date.source.isEstimate) context.getString(R.string.cd_photo_estimated, label)
        else context.getString(R.string.cd_photo_taken, label)
    }
}

@Composable
private fun PhotoDetail(photo: PickedPhoto, frameNumber: Int, onRemove: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        // The frame on a loupe: film black around the photo, its LED date in the corner.
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(MaterialTheme.shapes.small)
                .background(Palette.Film),
        ) {
            AsyncImage(
                model = remember(photo.uri) { ImageRequest.Builder(context).data(photo.uri).crossfade(150).build() },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(8.dp),
            )
            Box(Modifier.align(Alignment.BottomEnd).padding(14.dp)) {
                DateBadge(photo.date, fontSize = 20.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("▸$frameNumber", style = LabelMono, color = Palette.EdgePrint)
        Spacer(Modifier.height(6.dp))

        val (title, body, tone) = when (val d = photo.date) {
            is DateState.Found -> Triple(
                DateLabels.sourceTitle(d.date.source),
                DateLabels.sourceBody(d.date.source),
                if (d.date.source.isEstimate) Palette.Estimate else Palette.InkMid,
            )
            DateState.Missing -> Triple(R.string.source_none_title, R.string.source_none_body, Palette.Problem)
            DateState.Unreadable -> Triple(R.string.source_unreadable_title, R.string.source_unreadable_body, Palette.Problem)
            DateState.Reading -> Triple(R.string.summary_reading, null, Palette.InkMid)
        }
        val found = photo.date as? DateState.Found
        if (found != null) {
            Text(
                text = DateLabels.full(context, found.date.local),
                fontFamily = SerifFamily,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                color = Palette.Ink,
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(stringResource(title).uppercase(), style = LabelMono, color = tone)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = Palette.InkMid)
        }
        found?.let { DateLabels.offsetLabel(it.date) }?.let { offset ->
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.detail_time_offset, offset),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.InkLow,
            )
        }
        Spacer(Modifier.height(24.dp))
        PlateButton(
            onClick = onRemove,
            modifier = Modifier.fillMaxWidth(),
            container = Palette.PaperDeep,
            content = Palette.Ink,
            outline = Palette.InkLow,
            minHeight = 48.dp,
        ) {
            Text(stringResource(R.string.action_remove_photo), style = MaterialTheme.typography.labelLarge)
        }
    }
}
