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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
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
import com.luminalabs.datestamp.ui.components.LedDateText
import com.luminalabs.datestamp.ui.theme.Palette
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Screen 1: build the batch. Photos come from the system photo picker (no storage
 * permission) or from another app's share sheet. Each tile already shows the date
 * that will be stamped, so problems (estimated or missing dates) are visible before
 * any work is done.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickScreen(viewModel: PickViewModel) {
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
                        // Also runs if the screen goes away (rotation) while the undo is showing.
                        if (!undone) viewModel.finalizeRemove(event.photo)
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.photos.isEmpty()) stringResource(R.string.app_name)
                        else stringResource(R.string.title_photos),
                    )
                },
                actions = {
                    if (state.photos.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.selection_count, state.count, Selection.MAX_PHOTOS),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.isFull) Palette.Led else Palette.TextMid,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        TextButton(onClick = { confirmClear = true }) {
                            Text(stringResource(R.string.action_clear))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = Palette.Chrome,
                ),
            )
        },
        bottomBar = {
            if (state.photos.isNotEmpty()) {
                BatchBar(
                    canAdd = !state.isFull,
                    onAdd = pick,
                    onNext = {
                        scope.launch { snackbar.showSnackbar(context.getString(R.string.next_coming)) }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.photos.isEmpty()) {
            EmptyState(onPick = pick, modifier = Modifier.padding(padding))
        } else {
            Column(Modifier.padding(padding)) {
                Summary(state, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                PhotoGrid(
                    photos = state.photos,
                    onOpen = { detailKey = it.key },
                    onRemove = { viewModel.remove(it.key) },
                )
            }
        }
    }

    val detail = state.photos.firstOrNull { it.key == detailKey }
    LaunchedEffect(detail == null) { if (detail == null) detailKey = null }
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailKey = null },
            sheetState = sheetState,
            containerColor = Palette.Sheet,
        ) {
            PhotoDetail(
                photo = detail,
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
            title = { Text(stringResource(R.string.clear_title)) },
            text = { Text(stringResource(R.string.clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clear()
                }) { Text(stringResource(R.string.clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = Palette.Sheet,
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

@Composable
private fun EmptyState(onPick: () -> Unit, modifier: Modifier = Modifier) {
    val today = remember { LedDate.classic(LocalDateTime.now()) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val viewport = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = viewport)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            // The product in one glance: a lit date-back imprint of today.
            LedDateText(text = today, fontSize = 52.sp)
            Spacer(Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Palette.TextHigh,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.empty_body),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.TextMid,
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onPick,
                modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.empty_action), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(36.dp))
            Promise(Icons.Outlined.PhotoLibrary, stringResource(R.string.empty_promise_limit))
            Promise(Icons.Outlined.CloudOff, stringResource(R.string.empty_promise_offline))
            Promise(Icons.Outlined.FileCopy, stringResource(R.string.empty_promise_originals))
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = Palette.TextLow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.empty_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.TextLow,
                )
            }
        }
        }
    }
}

@Composable
private fun Promise(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Palette.TextLow, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Palette.TextMid)
    }
}

@Composable
private fun Summary(state: PickUiState, modifier: Modifier = Modifier) {
    if (state.readingCount > 0) {
        Column(modifier) {
            Text(
                text = stringResource(R.string.summary_reading),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.TextMid,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (state.count - state.readingCount).toFloat() / state.count },
                modifier = Modifier.fillMaxWidth(),
                color = Palette.Led,
                trackColor = Palette.Raised,
            )
        }
        return
    }
    val photos = pluralStringResource(R.plurals.summary_photos, state.count, state.count)
    val estimated = pluralStringResource(R.plurals.summary_estimated, state.estimatedCount, state.estimatedCount)
    val missing = pluralStringResource(R.plurals.summary_missing, state.missingCount, state.missingCount)
    val unreadable = pluralStringResource(R.plurals.summary_unreadable, state.unreadableCount, state.unreadableCount)
    val allCamera = stringResource(R.string.summary_all_camera)
    val text = buildAnnotatedString {
        append(photos)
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
    Text(text, modifier = modifier, style = MaterialTheme.typography.bodyMedium, color = Palette.TextMid)
}

private const val SEPARATOR = "  ·  "

@Composable
private fun PhotoGrid(
    photos: List<PickedPhoto>,
    onOpen: (PickedPhoto) -> Unit,
    onRemove: (PickedPhoto) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(photos, key = { it.key }) { photo ->
            PhotoTile(
                photo = photo,
                onOpen = { onOpen(photo) },
                onRemove = { onRemove(photo) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun PhotoTile(
    photo: PickedPhoto,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val description = tileDescription(context, photo.date)
    val openLabel = stringResource(R.string.cd_open_details)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.small)
            .background(Palette.Tile)
            .clickable(onClickLabel = openLabel, onClick = onOpen)
            .semantics { contentDescription = description },
    ) {
        AsyncImage(
            model = remember(photo.uri) {
                ImageRequest.Builder(context).data(photo.uri).crossfade(150).build()
            },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (photo.date is DateState.Unreadable) {
            Icon(
                Icons.Outlined.BrokenImage,
                contentDescription = null,
                tint = Palette.TextLow,
                modifier = Modifier.align(Alignment.Center).size(28.dp),
            )
        }
        // Darkens the corner so the LED reads on bright skies and white walls.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(40.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))),
        )
        Crossfade(
            targetState = photo.date,
            animationSpec = tween(durationMillis = 180),
            label = "tile-date",
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 7.dp, bottom = 6.dp),
        ) { date -> DateBadge(date, fontSize = 11.sp) }
        IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
            Box(
                Modifier
                    .size(26.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_remove_photo),
                    tint = Palette.TextHigh,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * The stamp preview. Colour says how far to trust the date: LED orange = from the camera,
 * amber = estimated, red-orange dashes = none. A dot before amber dates repeats the
 * meaning without colour.
 */
@Composable
private fun DateBadge(date: DateState, fontSize: TextUnit) {
    when (date) {
        DateState.Reading -> LedDateText(LedDate.UNKNOWN, fontSize = fontSize, lit = false, tick = false)
        DateState.Missing, DateState.Unreadable ->
            LedDateText(LedDate.UNKNOWN, fontSize = fontSize, color = Palette.Problem, tick = false, glow = false)
        is DateState.Found -> {
            val estimate = date.date.source.isEstimate
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (estimate) {
                    Box(Modifier.size(5.dp).background(Palette.Estimate, CircleShape))
                    Spacer(Modifier.width(5.dp))
                }
                LedDateText(
                    text = LedDate.classic(date.date.local),
                    fontSize = fontSize,
                    color = if (estimate) Palette.Estimate else Palette.Led,
                )
            }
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
private fun BatchBar(canAdd: Boolean, onAdd: () -> Unit, onNext: () -> Unit) {
    Surface(color = Palette.Chrome) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onAdd,
                enabled = canAdd,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_add_more))
            }
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.action_next))
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PhotoDetail(photo: PickedPhoto, onRemove: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        AsyncImage(
            model = remember(photo.uri) { ImageRequest.Builder(context).data(photo.uri).crossfade(150).build() },
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Palette.Tile),
        )
        Spacer(Modifier.height(24.dp))
        DateBadge(photo.date, fontSize = 30.sp)
        Spacer(Modifier.height(16.dp))

        val (title, body, tone) = when (val d = photo.date) {
            is DateState.Found -> Triple(
                DateLabels.sourceTitle(d.date.source),
                DateLabels.sourceBody(d.date.source),
                if (d.date.source.isEstimate) Palette.Estimate else Palette.TextHigh,
            )
            DateState.Missing -> Triple(R.string.source_none_title, R.string.source_none_body, Palette.Problem)
            DateState.Unreadable -> Triple(R.string.source_unreadable_title, R.string.source_unreadable_body, Palette.Problem)
            DateState.Reading -> Triple(R.string.summary_reading, null, Palette.TextMid)
        }
        val found = photo.date as? DateState.Found
        if (found != null) {
            Text(
                text = DateLabels.full(context, found.date.local),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.TextHigh,
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = tone)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = Palette.TextMid)
        }
        found?.let { DateLabels.offsetLabel(it.date) }?.let { offset ->
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.detail_time_offset, offset),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextLow,
            )
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(
            onClick = onRemove,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.action_remove_photo))
        }
    }
}
