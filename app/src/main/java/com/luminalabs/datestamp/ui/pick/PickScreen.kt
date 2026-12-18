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
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.font.FontWeight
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
import com.luminalabs.datestamp.monetize.AdBanner
import com.luminalabs.datestamp.monetize.BannerSpot
import com.luminalabs.datestamp.ui.components.AluButton
import com.luminalabs.datestamp.ui.components.AluDialog
import com.luminalabs.datestamp.ui.components.AluSheet
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.Bezel
import com.luminalabs.datestamp.ui.components.BlockBar
import com.luminalabs.datestamp.ui.components.BodyTopBar
import com.luminalabs.datestamp.ui.components.CameraSnackbarHost
import com.luminalabs.datestamp.ui.components.Dock
import com.luminalabs.datestamp.ui.components.GlossButton
import com.luminalabs.datestamp.ui.components.HelpText
import com.luminalabs.datestamp.ui.components.KeyLabel
import com.luminalabs.datestamp.ui.components.LedDateText
import com.luminalabs.datestamp.ui.components.LedDot
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.Osd
import com.luminalabs.datestamp.ui.components.SectionLabel
import com.luminalabs.datestamp.ui.components.brushedAlu
import com.luminalabs.datestamp.ui.components.rememberReducedMotion
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.OsdText
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Screen 1: build the batch. Photos come from the system photo picker (no storage
 * permission) or another app's share sheet. They show on the camera's screen as an index
 * view, each with the date that will be stamped already lit in its corner, so estimated
 * or missing dates show before any work is done.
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
                        // Also runs if the screen goes away (rotation) while the undo shows.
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
            .brushedAlu(),
    ) {
        Column(Modifier.fillMaxSize()) {
            BodyTopBar(
                title = stringResource(R.string.app_name),
                sub = if (state.count > 0) stringResource(R.string.selection_count, state.count, Selection.MAX_PHOTOS) else null,
            ) {
                if (state.count > 0) {
                    AluButton(
                        onClick = { confirmClear = true },
                        minHeight = 44.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) { KeyLabel(stringResource(R.string.action_clear)) }
                }
                AppMenu(menu)
            }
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
                    Column(Modifier.fillMaxSize()) {
                        // Ad spot 1 of 2: under the top bar, far from Add and Next at the
                        // bottom. It shows only after the first saved batch, and never for Pro.
                        AdBanner(BannerSpot.PHOTOS, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp))
                        IndexScreen(
                            state = state,
                            onOpen = { detailKey = it.key },
                            onRemove = { viewModel.remove(it.key) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                        )
                    }
                }
            }
            if (state.photos.isNotEmpty()) {
                Dock {
                    AluButton(onClick = pick, enabled = !state.isFull, contentPadding = PaddingValues(horizontal = 14.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Palette.Engrave, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        KeyLabel(stringResource(R.string.action_add_more))
                    }
                    GlossButton(
                        title = stringResource(R.string.action_next),
                        subtitle = stringResource(R.string.next_sub),
                        onClick = onNext,
                        enabled = state.readingCount == 0 && stampable > 0,
                        modifier = Modifier.weight(1f),
                        trailing = {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Palette.OsdMid,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
        CameraSnackbarHost(
            state = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.photos.isEmpty()) 16.dp else 100.dp),
        )
    }

    val detail = state.photos.firstOrNull { it.key == detailKey }
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        AluSheet(onDismissRequest = { detailKey = null }, sheetState = sheetState) {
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
        AluDialog(
            onDismissRequest = { confirmClear = false },
            title = stringResource(R.string.clear_title),
            body = stringResource(R.string.clear_body),
            confirmLabel = stringResource(R.string.clear_confirm),
            onConfirm = {
                confirmClear = false
                viewModel.clear()
            },
            dismissLabel = stringResource(R.string.cancel),
            danger = true,
        )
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
 * - Android 13+ (and 11-12 with the picker module update) uses the system picker, which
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

// ---- Empty state --------------------------------------------------------------------------

/**
 * First run: the camera is on with no photo in it. The screen says NO IMAGE, and today's
 * date lights up in the corner a moment later: the whole product in one picture. The
 * light-up plays once per visit and is skipped under reduced motion.
 */
@Composable
private fun EmptyState(onPick: () -> Unit) {
    val today = remember { LedDate.classic(LocalDateTime.now()) }
    val reduce = rememberReducedMotion()
    val dateLight = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduce) {
            delay(380)
            dateLight.animateTo(1f, tween(Motion.SCREEN, easing = Motion.EaseOut))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(min = viewport)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Bezel(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
                ) {
                    Osd(stringResource(R.string.osd_no_image), Modifier.align(Alignment.TopStart).padding(12.dp))
                    Osd(
                        stringResource(R.string.selection_count, 0, Selection.MAX_PHOTOS),
                        Modifier.align(Alignment.TopEnd).padding(12.dp),
                        color = Palette.OsdMid,
                    )
                    Icon(
                        Icons.Outlined.Image,
                        contentDescription = null,
                        tint = Palette.OsdLow.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp),
                    )
                    LedDateText(
                        text = today,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp)
                            .alpha(dateLight.value),
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.empty_title),
                    fontFamily = UiFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    lineHeight = 31.sp,
                    color = Palette.Engrave,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.empty_body),
                    fontFamily = UiFamily,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = Palette.EngraveMid,
                )
                Spacer(Modifier.height(22.dp))
                GlossButton(
                    title = stringResource(R.string.empty_action),
                    subtitle = stringResource(R.string.add_sub),
                    onClick = onPick,
                    modifier = Modifier.fillMaxWidth(),
                    trailing = {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Palette.OsdMid, modifier = Modifier.size(20.dp))
                    },
                )
                Spacer(Modifier.height(22.dp))
                Promise(stringResource(R.string.empty_promise_limit))
                Promise(stringResource(R.string.empty_promise_offline))
                Promise(stringResource(R.string.empty_promise_originals))
                Spacer(Modifier.height(12.dp))
                HelpText(stringResource(R.string.empty_share_hint))
            }
        }
    }
}

/** One promise, next to a small lit blue LED, like a status line printed on the body. */
@Composable
private fun Promise(text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        LedDot(color = Palette.BlueLed, lit = true, size = 7.dp)
        Spacer(Modifier.width(12.dp))
        Text(text, fontFamily = UiFamily, fontSize = 15.sp, lineHeight = 20.sp, color = Palette.Engrave)
    }
}

// ---- Index view ---------------------------------------------------------------------------

/** The photos on the camera's screen, like a camera's index view, summary along the top. */
@Composable
private fun IndexScreen(
    state: PickUiState,
    onOpen: (PickedPhoto) -> Unit,
    onRemove: (PickedPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    Bezel(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize()) {
            Summary(state, Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp))
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val columns = (maxWidth / 112.dp).toInt().coerceAtLeast(3)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.photos, key = { _, p -> p.key }, contentType = { _, _ -> "frame" }) { index, photo ->
                        Thumb(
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
    }
}

/** "36 FRAMES · 2 EST · 1 NO DATE" in the screen's pixel text, problems in colour. */
@Composable
private fun Summary(state: PickUiState, modifier: Modifier = Modifier) {
    if (state.readingCount > 0) {
        val read = state.count - state.readingCount
        Column(modifier.fillMaxWidth()) {
            Osd(
                stringResource(R.string.summary_reading_caps, read, state.count),
                color = Palette.OsdMid,
            )
            Spacer(Modifier.height(6.dp))
            BlockBar(progress = read.toFloat() / state.count.coerceAtLeast(1), blocks = 20)
        }
        return
    }
    val frames = pluralStringResource(R.plurals.summary_frames, state.count, state.count)
    val estimated = stringResource(R.string.summary_est, state.estimatedCount)
    val missing = stringResource(R.string.summary_no_date, state.missingCount)
    val unreadable = stringResource(R.string.summary_cant_open, state.unreadableCount)
    val allCamera = stringResource(R.string.summary_camera)
    // The plural sentences are what a screen reader reads; the caps line is for the eye.
    val spoken = buildList {
        add(pluralStringResource(R.plurals.summary_photos, state.count, state.count))
        if (state.estimatedCount > 0) add(pluralStringResource(R.plurals.summary_estimated, state.estimatedCount, state.estimatedCount))
        if (state.missingCount > 0) add(pluralStringResource(R.plurals.summary_missing, state.missingCount, state.missingCount))
        if (state.unreadableCount > 0) add(pluralStringResource(R.plurals.summary_unreadable, state.unreadableCount, state.unreadableCount))
    }.joinToString(". ")
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = Palette.Osd)) { append(frames) }
        val clean = state.estimatedCount == 0 && state.missingCount == 0 && state.unreadableCount == 0
        if (clean) {
            append(SEPARATOR)
            append(allCamera)
        }
        if (state.estimatedCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.EstimateLed)) { append(estimated) }
        }
        if (state.missingCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.ProblemLed)) { append(missing) }
        }
        if (state.unreadableCount > 0) {
            append(SEPARATOR)
            withStyle(SpanStyle(color = Palette.ProblemLed)) { append(unreadable) }
        }
    }
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = spoken },
        style = OsdText,
        color = Palette.OsdMid,
    )
}

private const val SEPARATOR = " · "

@Composable
private fun Thumb(
    photo: PickedPhoto,
    frameNumber: Int,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val description = tileDescription(context, photo.date)
    val openLabel = stringResource(R.string.cd_open_details)
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(shape)
            .background(Palette.BezelMid)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClickLabel = openLabel, onClick = onOpen)
            .semantics { contentDescription = description },
    ) {
        AsyncImage(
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
                tint = Palette.OsdLow,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp),
            )
        }
        // Darkens the top and bottom so the screen text and the LED read on bright photos.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(26.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(36.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))),
        )
        Osd(
            frameNumber.toString().padStart(3, '0'),
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 5.dp, top = 4.dp),
            color = Palette.OsdMid,
            fontSize = 9.sp,
        )
        val note = when (val d = photo.date) {
            is DateState.Found -> if (d.date.source.isEstimate) stringResource(R.string.edge_est) to Palette.EstimateLed else null
            DateState.Missing -> stringResource(R.string.edge_no_date) to Palette.ProblemLed
            DateState.Unreadable -> stringResource(R.string.edge_cant_open) to Palette.ProblemLed
            DateState.Reading -> null
        }
        if (note != null) {
            Osd(
                note.first,
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 5.dp, bottom = 22.dp),
                color = note.second,
                fontSize = 8.sp,
            )
        }
        Crossfade(
            targetState = photo.date,
            animationSpec = tween(Motion.SMALL, easing = Motion.EaseOut),
            label = "thumb-date",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 4.dp),
        ) { date -> DateBadge(date, fontSize = 10.sp) }
        RemoveChip(onRemove, Modifier.align(Alignment.TopEnd))
    }
}

/** 40 dp touch area, 22 dp visible disc: small on the photo, easy to hit. */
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
                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = Palette.Osd, modifier = Modifier.size(14.dp))
        }
    }
}

/**
 * The stamp preview. Its colour says how far to trust the date: LED orange = from the
 * camera, amber = estimated, red dashes = none.
 */
@Composable
private fun DateBadge(date: DateState, fontSize: TextUnit) {
    when (date) {
        DateState.Reading -> LedDateText(LedDate.UNKNOWN, fontSize = fontSize, lit = false, tick = false)
        DateState.Missing, DateState.Unreadable -> LedDateText(
            LedDate.UNKNOWN,
            fontSize = fontSize,
            color = Palette.ProblemLed,
            tick = false,
            glow = false,
        )
        is DateState.Found -> LedDateText(
            text = LedDate.classic(date.date.local),
            fontSize = fontSize,
            color = if (date.date.source.isEstimate) Palette.EstimateLed else Palette.Led,
        )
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

// ---- Detail sheet -------------------------------------------------------------------------

@Composable
private fun PhotoDetail(photo: PickedPhoto, frameNumber: Int, onRemove: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 6.dp),
    ) {
        // The photo on the camera's screen, its LED date in the corner.
        Bezel(
            Modifier
                .fillMaxWidth()
                .height(280.dp),
        ) {
            AsyncImage(
                model = remember(photo.uri) { ImageRequest.Builder(context).data(photo.uri).crossfade(150).build() },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Osd(
                frameNumber.toString().padStart(3, '0'),
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = Palette.OsdMid,
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
            ) { DateBadge(photo.date, fontSize = 20.sp) }
        }
        Spacer(Modifier.height(18.dp))

        val found = photo.date as? DateState.Found
        val (title, body) = when (val d = photo.date) {
            is DateState.Found -> DateLabels.sourceTitle(d.date.source) to DateLabels.sourceBody(d.date.source)
            DateState.Missing -> R.string.source_none_title to R.string.source_none_body
            DateState.Unreadable -> R.string.source_unreadable_title to R.string.source_unreadable_body
            DateState.Reading -> R.string.summary_reading to null
        }
        if (found != null) {
            Text(
                text = DateLabels.full(context, found.date.local),
                fontFamily = UiFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                color = Palette.Engrave,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
        }
        SectionLabel(stringResource(title))
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            HelpText(
                stringResource(body),
                warn = photo.date is DateState.Missing || photo.date is DateState.Unreadable || found?.date?.source?.isEstimate == true,
            )
        }
        found?.let { DateLabels.offsetLabel(it.date) }?.let { offset ->
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.detail_time_offset, offset), style = EngravedLabel)
        }
        Spacer(Modifier.height(22.dp))
        AluButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
            KeyLabel(stringResource(R.string.action_remove_photo), color = Palette.Problem)
        }
    }
}
