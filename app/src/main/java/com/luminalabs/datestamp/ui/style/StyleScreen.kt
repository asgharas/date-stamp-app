package com.luminalabs.datestamp.ui.style

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.monetize.AdBanner
import com.luminalabs.datestamp.monetize.Ads
import com.luminalabs.datestamp.monetize.BannerSpot
import com.luminalabs.datestamp.monetize.Rewarded
import com.luminalabs.datestamp.stamp.DateStyle
import com.luminalabs.datestamp.stamp.StampColors
import com.luminalabs.datestamp.stamp.StampEffect
import com.luminalabs.datestamp.stamp.StampFont
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampPosition
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.Swatch
import com.luminalabs.datestamp.stamp.TimeMode
import com.luminalabs.datestamp.ui.components.AluButton
import com.luminalabs.datestamp.ui.components.AluSheet
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.Bezel
import com.luminalabs.datestamp.ui.components.BodyTopBar
import com.luminalabs.datestamp.ui.components.Clicker
import com.luminalabs.datestamp.ui.components.Dock
import com.luminalabs.datestamp.ui.components.EngravedRule
import com.luminalabs.datestamp.ui.components.GlossButton
import com.luminalabs.datestamp.ui.components.HelpText
import com.luminalabs.datestamp.ui.components.KeyLabel
import com.luminalabs.datestamp.ui.components.Knob
import com.luminalabs.datestamp.ui.components.LedDot
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.Osd
import com.luminalabs.datestamp.ui.components.ProChip
import com.luminalabs.datestamp.ui.components.RoundKey
import com.luminalabs.datestamp.ui.components.ScreenMenu
import com.luminalabs.datestamp.ui.components.SectionLabel
import com.luminalabs.datestamp.ui.components.SegmentTrack
import com.luminalabs.datestamp.ui.components.SlideSwitch
import com.luminalabs.datestamp.ui.components.brushedAlu
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.components.raisedKey
import com.luminalabs.datestamp.ui.components.rememberDetent
import com.luminalabs.datestamp.ui.components.rememberReducedMotion
import com.luminalabs.datestamp.ui.pick.DateLabels
import com.luminalabs.datestamp.ui.pick.DateState
import com.luminalabs.datestamp.ui.pick.PickedPhoto
import com.luminalabs.datestamp.ui.theme.BodyCapsFamily
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screen 2: choose the camera and set the stamp. The preview sits on the camera's screen
 * and is drawn by the same code that writes the copies, so what you see is what you get.
 * Under it four tabs: CAMERA (pick a look, each look a made-up 2000s camera), STAMP (face,
 * ink, effect, format and place, set with knobs and keys), FRAME and COPY.
 *
 * Pro parts can be tried freely. Stamp always goes through [onStamp]; the app decides
 * there whether the batch needs an unlock (video, Pro or a free camera).
 */
@Composable
fun StyleScreen(
    photos: List<PickedPhoto>,
    viewModel: StyleViewModel,
    isPro: Boolean,
    menu: MenuActions,
    onBack: () -> Unit,
    onStamp: (List<StampItem>, StampSettings) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val manualDate by viewModel.manualDate.collectAsStateWithLifecycle()
    val adsReady by Ads.ready.collectAsStateWithLifecycle()

    val viewable = remember(photos) { photos.filter { it.date is DateState.Found || it.date is DateState.Missing } }
    val missing = photos.count { it.date is DateState.Missing }
    val unreadable = photos.count { it.date is DateState.Unreadable }
    val items = remember(photos, manualDate) { viewModel.itemsFor(photos) }
    val locked = settings.needsPro && !isPro
    var tab by rememberSaveable { mutableStateOf(EditorTab.CAMERA) }
    var askDate by rememberSaveable { mutableStateOf(false) }
    var shelfOpen by rememberSaveable { mutableStateOf(false) }
    val update: ((StampSettings) -> StampSettings) -> Unit = viewModel::update
    val camera = stringResource(cameraOf(settings.look).name)

    // A Pro part is in use: get the video ready now, so "Watch a video" never waits.
    LaunchedEffect(locked, adsReady) {
        if (locked && adsReady) Rewarded.preload(context)
    }

    Column(
        Modifier
            .fillMaxSize()
            .brushedAlu(),
    ) {
        BodyTopBar(
            title = stringResource(R.string.style_title),
            sub = pluralStringResource(R.plurals.editor_sub, items.size, items.size, camera.uppercase()),
            leading = {
                RoundKey(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
            },
        ) { AppMenu(menu) }

        Preview(
            photos = viewable,
            settings = settings,
            camera = camera,
            manualDate = manualDate,
            viewModel = viewModel,
            modifier = Modifier
                .weight(0.92f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        val tabNames = EditorTab.entries.associateWith { stringResource(it.label) }
        SegmentTrack(
            options = EditorTab.entries,
            selected = tab,
            label = { tabNames.getValue(it) },
            onSelect = { tab = it },
            alert = { it == EditorTab.COPY && missing > 0 && manualDate == null },
            role = Role.Tab,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                fadeIn(tween(Motion.SMALL, easing = Motion.EaseOut)) togetherWith
                    fadeOut(tween(Motion.PRESS, easing = Motion.EaseOut))
            },
            label = "editor",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { current ->
            // The panel's controls fill at least the visible area, so the banner at its end
            // starts below the fold: it comes into view only when someone scrolls past every
            // control, and never shows half-cut just above the Stamp key.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val viewport = maxHeight
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = PANEL_PADDING),
                ) {
                    Column(Modifier.heightIn(min = (viewport - PANEL_PADDING * 2).coerceAtLeast(0.dp))) {
                        when (current) {
                            EditorTab.CAMERA -> CameraPanel(
                                settings = settings,
                                isPro = isPro,
                                onPick = { look -> update { it.withLook(look) } },
                                onOpenShelf = { shelfOpen = true },
                            )
                            EditorTab.STAMP -> StampPanel(settings, isPro, update)
                            EditorTab.FRAME -> FramePanel(settings, isPro) { f -> update { it.copy(frame = f) } }
                            EditorTab.COPY -> CopyPanel(
                                settings = settings,
                                missing = missing,
                                unreadable = unreadable,
                                manualDate = manualDate,
                                nothing = items.isEmpty(),
                                onSetDate = { askDate = true },
                                onSkipDate = { viewModel.setManualDate(null) },
                                onKeepLocation = { v -> update { it.copy(keepLocation = v) } },
                            )
                        }
                    }
                    // Ad spot 2 of 2: at the very end of the panel, below the fold and a gap, so it
                    // never sits next to a control. Only after the first saved batch; never for Pro.
                    // The bottom gap keeps it clear of the Stamp dock when scrolled to the end.
                    AdBanner(BannerSpot.EDITOR, Modifier.padding(top = 24.dp, bottom = 16.dp))
                }
            }
        }

        Dock {
            GlossButton(
                title = pluralStringResource(R.plurals.stamp_title, items.size, items.size),
                subtitle = stringResource(if (locked) R.string.stamp_sub_pro else R.string.stamp_sub),
                onClick = { onStamp(items, settings) },
                enabled = items.isNotEmpty(),
                modifier = Modifier.weight(1f),
                trailing = if (locked) ({ ProChip() }) else null,
            )
        }
    }

    if (shelfOpen) {
        CameraShelf(
            settings = settings,
            isPro = isPro,
            onPick = { look -> update { it.withLook(look) } },
            onDismiss = { shelfOpen = false },
        )
    }

    if (askDate) {
        DateSetDialog(
            initial = manualDate,
            onPick = { viewModel.setManualDate(it); askDate = false },
            onDismiss = { askDate = false },
        )
    }
}

/** Vertical padding of an editor panel; the banner sits below one full panel of controls. */
private val PANEL_PADDING = 14.dp

private enum class EditorTab(val label: Int) {
    CAMERA(R.string.tab_camera),
    STAMP(R.string.tab_stamp),
    FRAME(R.string.tab_frame),
    COPY(R.string.tab_file),
}

// ---- Preview on the camera screen ---------------------------------------------------------

@Composable
private fun Preview(
    photos: List<PickedPhoto>,
    settings: StampSettings,
    camera: String,
    manualDate: LocalDate?,
    viewModel: StyleViewModel,
    modifier: Modifier,
) {
    Column(modifier) {
        if (photos.isEmpty()) {
            Bezel(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { Osd(stringResource(R.string.osd_no_image), Modifier.align(Alignment.Center)) }
            return@Column
        }
        val pager = rememberPagerState { photos.size }
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        var original by rememberSaveable { mutableStateOf(false) }
        Bezel(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            HorizontalPager(
                state = pager,
                key = { photos[it].key },
                modifier = Modifier.fillMaxSize(),
            ) { page -> PreviewPage(photos[page], page, photos.size, settings, manualDate, original, viewModel) }
            Osd(
                camera.uppercase(),
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                maxLines = 1,
            )
            Osd(
                stringResource(R.string.style_preview_counter, pager.currentPage + 1, photos.size),
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                color = Palette.OsdMid,
            )
            if (original) {
                Osd(
                    stringResource(R.string.ab_label),
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    color = Palette.Led,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundKey(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.cd_prev_photo),
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
                size = 40.dp,
            )
            val current = photos.getOrNull(pager.currentPage)
            val caption = when (val d = current?.date) {
                is DateState.Found -> DateLabels.short(context, d.date.local) +
                    if (d.date.source.isEstimate) " · " + stringResource(R.string.edge_est) else ""
                DateState.Missing -> manualDate?.let { DateLabels.short(context, it.atTime(12, 0)) }
                    ?: stringResource(R.string.edge_no_date)
                else -> ""
            }
            Text(
                caption,
                fontFamily = UiFamily,
                fontSize = 14.sp,
                color = Palette.EngraveMid,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
            AbKey(on = original, onToggle = { original = it })
            Spacer(Modifier.width(8.dp))
            RoundKey(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_next_photo),
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = pager.currentPage < photos.size - 1,
                size = 40.dp,
            )
        }
    }
}

@Composable
private fun PreviewPage(
    photo: PickedPhoto,
    page: Int,
    total: Int,
    settings: StampSettings,
    manualDate: LocalDate?,
    original: Boolean,
    viewModel: StyleViewModel,
) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(settings)
    val (date, hasTime) = when (val d = photo.date) {
        is DateState.Found -> d.date.local to true
        else -> manualDate?.atTime(12, 0) to false
    }
    // A knob turn changes the settings many times a second. collectLatest drops renders that
    // are already out of date, so the preview keeps up with the finger.
    val preview by produceState<Bitmap?>(null, photo.uri, date, hasTime, page) {
        snapshotFlow { latest }.collectLatest { s ->
            value = viewModel.preview(photo.uri, date, hasTime, s, frameNumber = page + 1)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = context.getString(R.string.cd_preview, page + 1, total) },
        contentAlignment = Alignment.Center,
    ) {
        if (original) {
            AsyncImage(
                model = remember(photo.uri) { ImageRequest.Builder(context).data(photo.uri).crossfade(120).build() },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 30.dp, horizontal = 8.dp),
            )
        } else {
            // Swap the rendered frame without a flash: the old one stays until the new is ready.
            Crossfade(targetState = preview, animationSpec = tween(150, easing = Motion.EaseOut), label = "preview") { bmp ->
                if (bmp != null) {
                    Image(
                        bitmap = remember(bmp) { bmp.asImageBitmap() },
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 30.dp, horizontal = 8.dp),
                    )
                }
            }
        }
        if (date == null) {
            Osd(
                stringResource(R.string.style_no_date_skipping).uppercase(),
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                color = Palette.ProblemLed,
                maxLines = 2,
            )
        }
    }
}

/** A/B key: shows the photo as it is now, without the stamp, until pressed again. */
@Composable
private fun AbKey(on: Boolean, onToggle: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val detent = rememberDetent()
    val shape = RoundedCornerShape(10.dp)
    val description = stringResource(R.string.cd_ab)
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .pressScale(interaction)
            .raisedKey(pressed || on, shape)
            .toggleable(value = on, interactionSource = interaction, indication = null, role = Role.Switch) {
                detent()
                onToggle(it)
            }
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LedDot(Palette.Led, lit = on, size = 6.dp)
        Spacer(Modifier.width(6.dp))
        KeyLabel(stringResource(R.string.ab_label))
    }
}

// ---- Camera tab ---------------------------------------------------------------------------

@Composable
private fun CameraPanel(
    settings: StampSettings,
    isPro: Boolean,
    onPick: (StampLook) -> Unit,
    onOpenShelf: () -> Unit,
) {
    val current = settings.look
    val looks = StampLook.entries
    val index = current?.let { looks.indexOf(it) } ?: -1
    SectionLabel(
        text = if (index >= 0) stringResource(R.string.camera_count, index + 1, looks.size) else stringResource(cameraOf(null).name),
        trailing = {
            AluButton(onClick = onOpenShelf, minHeight = 40.dp, contentPadding = PaddingValues(horizontal = 12.dp)) {
                KeyLabel(stringResource(R.string.shelf_open))
            }
        },
    )
    Spacer(Modifier.height(10.dp))
    // Starts on the camera in use; your own mix comes first when no camera matches.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceAtLeast(0))
    val reduceMotion = rememberReducedMotion()
    val firstPass = remember { booleanArrayOf(true) }
    // Keeps the camera in use on screen: centred when the panel opens, and brought into
    // view when it changes off screen (a pick from the shelf, a reset). A tap on a card
    // that already shows in full leaves the row where it is.
    LaunchedEffect(current) {
        val first = firstPass[0]
        firstPass[0] = false
        if (current == null) {
            if (reduceMotion || first) listState.scrollToItem(0) else listState.animateScrollToItem(0)
        } else {
            listState.reveal(key = current.name, index = index, animate = !first && !reduceMotion, centreAlways = first)
        }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        if (current == null) {
            item(key = "mix") {
                CameraCard(look = null, settings = settings, selected = true, showPro = !isPro, onClick = {}, modifier = Modifier.width(150.dp))
            }
        }
        items(looks, key = { it.name }) { look ->
            CameraCard(
                look = look,
                settings = look.settings,
                selected = look == current,
                showPro = !isPro,
                onClick = { onPick(look) },
                modifier = Modifier.width(150.dp),
            )
        }
    }
    if (current?.pro == true && !isPro) {
        Spacer(Modifier.height(12.dp))
        HelpText(stringResource(R.string.shelf_use_pro))
    }
}

/**
 * Scrolls a row so the item with [key] (at [index]) shows in full, centred. Does nothing
 * when it already shows in full, unless [centreAlways].
 */
private suspend fun LazyListState.reveal(key: Any, index: Int, animate: Boolean, centreAlways: Boolean) {
    snapshotFlow { layoutInfo.viewportSize.width }.first { it > 0 }
    fun shown() = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
    val start = layoutInfo.viewportStartOffset
    val end = layoutInfo.viewportEndOffset
    var info = shown()
    if (!centreAlways && info != null && info.offset >= start && info.offset + info.size <= end) return
    if (info == null) {
        scrollToItem(index)
        info = shown() ?: return
    }
    val delta = (info.offset - start - (end - start - info.size) / 2).toFloat()
    if (delta == 0f) return
    if (animate) animateScrollBy(delta, tween(Motion.SCREEN, easing = Motion.EaseInOut)) else scrollBy(delta)
}

private enum class ShelfFilter { ALL, FREE, PRO }

/** Every camera at once, two to a row, with All / Free / Pro along the top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraShelf(settings: StampSettings, isPro: Boolean, onPick: (StampLook) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf(ShelfFilter.ALL) }
    val looks = StampLook.entries
    val free = looks.count { !it.pro }
    val names = mapOf(
        ShelfFilter.ALL to stringResource(R.string.shelf_all, looks.size),
        ShelfFilter.FREE to stringResource(R.string.shelf_free, free),
        ShelfFilter.PRO to stringResource(R.string.shelf_pro, looks.size - free),
    )
    AluSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Text(
            stringResource(R.string.shelf_title),
            fontFamily = UiFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = Palette.Engrave,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        if (!isPro) {
            SegmentTrack(
                options = ShelfFilter.entries,
                selected = filter,
                label = { names.getValue(it) },
                onSelect = { filter = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
        val shown = when (filter) {
            ShelfFilter.ALL -> looks
            ShelfFilter.FREE -> looks.filter { !it.pro }
            ShelfFilter.PRO -> looks.filter { it.pro }
        }
        // Opens on the camera in use, and finds it again when the filter changes.
        val inUse = settings.look?.let { shown.indexOf(it) }?.coerceAtLeast(0) ?: 0
        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = inUse)
        LaunchedEffect(filter) { gridState.scrollToItem(inUse) }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(152.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .navigationBarsPadding(),
        ) {
            items(shown, key = { it.name }) { look ->
                CameraCard(
                    look = look,
                    settings = look.settings,
                    selected = look == settings.look,
                    showPro = !isPro,
                    onClick = {
                        onPick(look)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                )
            }
        }
    }
}

// ---- Stamp tab ----------------------------------------------------------------------------

@Composable
private fun StampPanel(settings: StampSettings, isPro: Boolean, update: ((StampSettings) -> StampSettings) -> Unit) {
    // Face
    SectionLabel(stringResource(R.string.section_face))
    Spacer(Modifier.height(10.dp))
    FaceRow(settings, isPro) { f -> update { it.copy(font = f) } }

    // Ink
    Spacer(Modifier.height(22.dp))
    SectionLabel(stringResource(R.string.section_ink))
    Spacer(Modifier.height(10.dp))
    if (settings.inkOnPaper) {
        HelpText(stringResource(R.string.ink_on_paper_note), warn = true)
        Spacer(Modifier.height(10.dp))
    }
    InkKeys(settings, isPro) { c -> update { it.copy(color = c) } }

    // Effect and its strength
    Spacer(Modifier.height(22.dp))
    SectionLabel(stringResource(R.string.section_effect))
    Spacer(Modifier.height(10.dp))
    val effectNames = StampEffect.entries.associateWith { stringResource(effectName(it)) }
    val effectSpoken = StampEffect.entries.associateWith {
        if (it.pro && !isPro) stringResource(R.string.cd_pro_item, effectNames.getValue(it)) else effectNames.getValue(it)
    }
    Row(verticalAlignment = Alignment.Top) {
        ScreenMenu(
            options = StampEffect.entries,
            selected = settings.effect,
            label = { effectNames.getValue(it) },
            description = { effectSpoken.getValue(it) },
            onSelect = { e -> update { it.copy(effect = e) } },
            modifier = Modifier.weight(1f),
        ) { effect, _ -> if (effect.pro && !isPro) ProChip() }
        Spacer(Modifier.width(12.dp))
        val strength = stringResource(R.string.knob_strength)
        Knob(
            label = strength,
            value = settings.opacity,
            range = StampSettings.MIN_OPACITY..1f,
            steps = 14,
            onValueChange = { v -> update { it.copy(opacity = v) } },
            display = { (it * 100).roundToInt().toString() },
            spoken = spokenPercent { it * 100 },
            unit = stringResource(R.string.unit_percent),
            decreaseLabel = stringResource(R.string.cd_less, strength),
            increaseLabel = stringResource(R.string.cd_more, strength),
        )
    }

    // Date format
    Spacer(Modifier.height(22.dp))
    SectionLabel(stringResource(R.string.section_print))
    Spacer(Modifier.height(10.dp))
    val font = settings.font
    val styleNames = DateStyle.entries.associateWith { stringResource(styleName(it)) }
    ScreenMenu(
        options = DateStyle.entries,
        selected = settings.style,
        label = { styleNames.getValue(it) },
        enabled = { it.supportedBy(font) },
        onSelect = { st -> update { it.copy(style = st) } },
    ) { style, _ ->
        val sample = remember(font, style, settings.order) { sampleText(font, style, settings.order) }
        Text(
            sample,
            fontFamily = stampFamily(font),
            fontSize = 13.sp,
            color = Palette.Led,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
    if (DateStyle.entries.any { !it.supportedBy(font) }) {
        Spacer(Modifier.height(8.dp))
        HelpText(stringResource(R.string.date_style_limited, stringResource(fontName(font))))
    }

    if (settings.style.usesOrder) {
        Spacer(Modifier.height(18.dp))
        SectionLabel(stringResource(R.string.section_order))
        Spacer(Modifier.height(10.dp))
        val orderNames = StampOrder.entries.associateWith { stringResource(orderLabel(it)) }
        val orderSpoken = StampOrder.entries.associateWith { stringResource(orderDescription(it)) }
        SegmentTrack(
            options = StampOrder.entries,
            selected = settings.order,
            label = { orderNames.getValue(it) },
            description = { orderSpoken.getValue(it) },
            onSelect = { o -> update { it.copy(order = o) } },
        )
    }

    // Time
    Spacer(Modifier.height(18.dp))
    SectionLabel(stringResource(R.string.section_time))
    Spacer(Modifier.height(10.dp))
    val timeNames = TimeMode.entries.associateWith { stringResource(timeName(it)) }
    SegmentTrack(
        options = TimeMode.entries,
        selected = settings.time,
        label = { timeNames.getValue(it) },
        onSelect = { t -> update { it.copy(time = t) } },
    )
    Spacer(Modifier.height(6.dp))
    HelpText(stringResource(R.string.style_time_body))
    if (settings.time != TimeMode.OFF) {
        Spacer(Modifier.height(6.dp))
        SlideSwitch(
            checked = settings.hour12 && font.letters,
            onCheckedChange = { v -> update { it.copy(hour12 = v) } },
            label = stringResource(R.string.time_12h),
            body = stringResource(if (font.letters) R.string.time_12h_body else R.string.time_12h_no_letters),
            enabled = font.letters,
        )
    }

    // Size and place
    Spacer(Modifier.height(22.dp))
    SectionLabel(stringResource(R.string.section_dial))
    Spacer(Modifier.height(10.dp))
    PlaceControls(settings, update)
}

/** Spoken value for a 0..1 knob, as a whole percent. */
/** TalkBack text for a knob shown in percent: "45 percent", from the string resource. */
@Composable
private fun spokenPercent(toPercent: (Float) -> Float): (Float) -> String {
    val context = LocalContext.current
    return { context.getString(R.string.spoken_percent, toPercent(it).roundToInt()) }
}

/** TalkBack text for the hue knob: "120 degrees". */
@Composable
private fun spokenDegrees(): (Float) -> String {
    val context = LocalContext.current
    return { context.getString(R.string.spoken_degrees, it.roundToInt()) }
}

/** The 18 faces as keys in one row; each key prints the date in its face. */
@Composable
private fun FaceRow(settings: StampSettings, isPro: Boolean, onSelect: (StampFont) -> Unit) {
    val fonts = StampFont.entries
    val state = rememberLazyListState(initialFirstVisibleItemIndex = fonts.indexOf(settings.font).coerceAtLeast(0))
    LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        items(fonts, key = { it.name }) { font ->
            val name = stringResource(fontName(font))
            val description = if (font.pro && !isPro) stringResource(R.string.cd_pro_item, name) else name
            SelectKey(
                selected = font == settings.font,
                description = description,
                onClick = { onSelect(font) },
                modifier = Modifier.width(112.dp),
            ) { selected ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StampSample(settings.copy(font = font).onScreen(), fontSize = 13.sp)
                }
                Spacer(Modifier.height(6.dp))
                // The Pro mark sits beside the name, never on the sample, so the whole date
                // stays readable. Every key keeps the same label height, with or without it.
                Row(
                    Modifier.heightIn(min = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        name.uppercase(),
                        fontFamily = BodyCapsFamily,
                        fontSize = 9.sp,
                        letterSpacing = 0.08.em,
                        color = if (selected) Palette.Osd else Palette.EngraveMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (font.pro && !isPro) {
                        Spacer(Modifier.width(5.dp))
                        ProChip(text = "P")
                    }
                }
            }
        }
    }
}

/**
 * A raised key that can be chosen: up when not, pushed into a dark well with a blue edge
 * when chosen, like a selected item on a 2000s camera. Ticks once when it changes.
 */
@Composable
private fun SelectKey(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (selected: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val detent = rememberDetent()
    val shape = RoundedCornerShape(12.dp)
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
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) { content(selected) }
    }
}

/** Ink keys: round colour caps, the chosen one ringed; the last key mixes a colour. */
@Composable
private fun InkKeys(settings: StampSettings, isPro: Boolean, onSelect: (Long) -> Unit) {
    val swatches: List<Swatch?> = remember { StampColors.FREE + StampColors.PRO + null }
    val isCustom = StampColors.swatchOf(settings.color) == null
    // The mix knobs start at the colour in use, so a tap on Mix begins near it.
    val start = remember { StampColors.hueShadeOf(settings.color) }
    var hue by remember { mutableFloatStateOf(start.first) }
    var shade by remember { mutableFloatStateOf(start.second) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / 50.dp).toInt().coerceIn(4, 8)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { swatch ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (swatch != null) {
                                val name = stringResource(colorName(swatch.id))
                                val pro = !StampColors.isFree(swatch.color)
                                InkKey(
                                    fill = Brush.verticalGradient(listOf(Color(swatch.color), Color(swatch.color))),
                                    selected = swatch.color == settings.color,
                                    pro = pro && !isPro,
                                    description = if (pro && !isPro) stringResource(R.string.cd_pro_item, name) else name,
                                ) { onSelect(swatch.color) }
                            } else {
                                val name = stringResource(R.string.section_mix)
                                InkKey(
                                    fill = Brush.sweepGradient((0..6).map { Color.hsv((it * 60f) % 360f, 0.85f, 1f) }),
                                    selected = isCustom,
                                    pro = !isPro,
                                    description = if (!isPro) stringResource(R.string.cd_pro_item, name) else name,
                                ) { onSelect(StampColors.custom(hue, shade)) }
                            }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    if (isCustom) {
        Spacer(Modifier.height(18.dp))
        SectionLabel(stringResource(R.string.section_mix))
        Spacer(Modifier.height(10.dp))
        val hueLabel = stringResource(R.string.knob_hue)
        val shadeLabel = stringResource(R.string.knob_shade)
        val degrees = stringResource(R.string.unit_degrees)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Knob(
                label = hueLabel,
                value = hue,
                range = 0f..360f,
                steps = 72,
                onValueChange = { hue = it; onSelect(StampColors.custom(hue, shade)) },
                display = { it.roundToInt().toString() },
                spoken = spokenDegrees(),
                unit = degrees,
                decreaseLabel = stringResource(R.string.cd_less, hueLabel),
                increaseLabel = stringResource(R.string.cd_more, hueLabel),
                ring = remember { Brush.sweepGradient((0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }) },
            )
            Knob(
                label = shadeLabel,
                value = shade,
                range = 0f..1f,
                steps = 20,
                onValueChange = { shade = it; onSelect(StampColors.custom(hue, shade)) },
                display = { (it * 100).roundToInt().toString() },
                spoken = spokenPercent { it * 100 },
                unit = stringResource(R.string.unit_percent),
                decreaseLabel = stringResource(R.string.cd_less, shadeLabel),
                increaseLabel = stringResource(R.string.cd_more, shadeLabel),
                ring = Brush.sweepGradient(listOf(0f, 0.5f, 1f, 0f).map { Color(StampColors.custom(hue, it)) }),
            )
        }
    }
}

@Composable
private fun InkKey(fill: Brush, selected: Boolean, pro: Boolean, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val detent = rememberDetent()
    Box(
        Modifier
            .size(48.dp)
            .pressScale(interaction, 0.92f)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton) {
                if (!selected) detent()
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .border(if (selected) 2.dp else 1.dp, if (selected) Palette.SelectHi else Palette.AluEdge, CircleShape)
                .padding(if (selected) 4.dp else 3.dp)
                .background(fill, CircleShape)
                .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
        )
        if (pro) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(9.dp)
                    .background(Brush.verticalGradient(listOf(Palette.ProHi, Palette.ProLo)), CircleShape)
                    .border(1.dp, Palette.ProLo, CircleShape),
            )
        }
    }
}

/** Corner pad, then Size and Edge knobs, then a reset key. */
@Composable
private fun PlaceControls(settings: StampSettings, update: ((StampSettings) -> StampSettings) -> Unit) {
    val paper = settings.frame.paper
    Row(verticalAlignment = Alignment.CenterVertically) {
        CornerPad(settings.position, paperOnly = paper, onSelect = { p -> update { it.copy(position = p) } })
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(positionName(settings.position)),
                fontFamily = UiFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Palette.Engrave,
            )
            Spacer(Modifier.height(4.dp))
            HelpText(stringResource(if (paper) R.string.corner_paper_only else R.string.place_note))
        }
    }
    Spacer(Modifier.height(16.dp))
    val sizeLabel = stringResource(R.string.knob_size)
    val edgeLabel = stringResource(R.string.knob_edge)
    val percent = stringResource(R.string.unit_percent)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Knob(
            label = sizeLabel,
            value = settings.size,
            range = StampSettings.MIN_SIZE..StampSettings.MAX_SIZE,
            steps = 26,
            onValueChange = { v -> update { it.copy(size = v) } },
            display = { (it / StampSettings.DEFAULT_SIZE * 100).roundToInt().toString() },
            spoken = spokenPercent { it / StampSettings.DEFAULT_SIZE * 100 },
            unit = percent,
            decreaseLabel = stringResource(R.string.cd_less, sizeLabel),
            increaseLabel = stringResource(R.string.cd_more, sizeLabel),
        )
        Knob(
            label = edgeLabel,
            value = settings.margin,
            range = StampSettings.MIN_MARGIN..StampSettings.MAX_MARGIN,
            steps = 18,
            onValueChange = { v -> update { it.copy(margin = v) } },
            display = { "${(it * 1000).roundToInt() / 10f}" },
            spoken = { "${(it * 1000).roundToInt() / 10f} $percent" },
            unit = percent,
            enabled = !paper,
            decreaseLabel = stringResource(R.string.cd_less, edgeLabel),
            increaseLabel = stringResource(R.string.cd_more, edgeLabel),
        )
    }
    Spacer(Modifier.height(12.dp))
    AluButton(
        onClick = {
            update {
                it.copy(
                    size = StampSettings.DEFAULT_SIZE,
                    margin = StampSettings.DEFAULT_MARGIN,
                    position = StampPosition.BOTTOM_RIGHT,
                )
            }
        },
        minHeight = 44.dp,
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) { KeyLabel(stringResource(R.string.place_reset)) }
}

// ---- Frame tab ----------------------------------------------------------------------------

@Composable
private fun FramePanel(settings: StampSettings, isPro: Boolean, onSelect: (StampFrame) -> Unit) {
    SectionLabel(stringResource(R.string.section_frame))
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StampFrame.entries.forEach { frame ->
            val name = stringResource(frameName(frame))
            val locked = frame.pro && !isPro
            SelectKey(
                selected = frame == settings.frame,
                description = if (locked) stringResource(R.string.cd_pro_item, name) else name,
                onClick = { onSelect(frame) },
                modifier = Modifier.weight(1f),
            ) { selected ->
                Box {
                    FrameThumb(
                        frame,
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.82f),
                    )
                    if (locked) ProChip(Modifier.align(Alignment.TopEnd), text = "P")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    name.uppercase(),
                    fontFamily = BodyCapsFamily,
                    fontSize = 9.sp,
                    letterSpacing = 0.08.em,
                    color = if (selected) Palette.Osd else Palette.EngraveMid,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    HelpText(stringResource(R.string.frame_note))
    if (settings.inkOnPaper) {
        Spacer(Modifier.height(8.dp))
        HelpText(stringResource(R.string.ink_on_paper_note), warn = true)
    }
}

/** The frame drawn to the renderer's proportions, so the thumbnail reads like the result. */
@Composable
private fun FrameThumb(frame: StampFrame, modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(3.dp))) {
        val w = size.width
        val h = size.height
        val stamp = Size(w * 0.22f, h * 0.035f)
        when (frame) {
            StampFrame.NONE -> {
                drawRect(PhotoDark)
                drawRoundRect(Palette.Led, Offset(w * 0.7f, h * 0.9f), stamp, CornerRadius(1f))
            }
            StampFrame.PRINT, StampFrame.INSTANT -> {
                val instant = frame == StampFrame.INSTANT
                val side = w * if (instant) 0.07f else 0.05f
                val foot = h * if (instant) 0.26f else 0.15f
                drawRect(if (instant) InstantWhite else PrintWhite)
                drawRect(PhotoDark, Offset(side, side), Size(w - side * 2, h - side - foot))
                drawRoundRect(PaperInk, Offset(w - side - stamp.width, h - foot / 2 - stamp.height / 2), stamp, CornerRadius(1f))
            }
            StampFrame.NEGATIVE -> {
                drawRect(FilmBase)
                val band = h * 0.16f
                drawRect(PhotoDark, Offset(w * 0.04f, band), Size(w * 0.92f, h - band * 2))
                val hole = Size(w * 0.08f, band * 0.42f)
                var x = w * 0.04f
                while (x + hole.width <= w) {
                    drawRoundRect(Sprocket, Offset(x, band / 2 - hole.height / 2), hole, CornerRadius(2f))
                    drawRoundRect(Sprocket, Offset(x, h - band / 2 - hole.height / 2), hole, CornerRadius(2f))
                    x += w * 0.17f
                }
                drawRoundRect(Palette.Led, Offset(w * 0.68f, h - band - h * 0.08f), stamp, CornerRadius(1f))
            }
        }
    }
}

// ---- Copy tab -----------------------------------------------------------------------------

@Composable
private fun CopyPanel(
    settings: StampSettings,
    missing: Int,
    unreadable: Int,
    manualDate: LocalDate?,
    nothing: Boolean,
    onSetDate: () -> Unit,
    onSkipDate: () -> Unit,
    onKeepLocation: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val clickOn by Clicker.enabled.collectAsStateWithLifecycle()
    if (missing > 0 || unreadable > 0) {
        SectionLabel(stringResource(R.string.section_no_date))
        Spacer(Modifier.height(10.dp))
        if (missing > 0) {
            HelpText(pluralStringResource(R.plurals.style_no_date_body, missing, missing))
            Spacer(Modifier.height(8.dp))
            Text(
                if (manualDate != null) {
                    stringResource(R.string.style_no_date_using, DateLabels.full(context, manualDate.atTime(12, 0)))
                } else {
                    stringResource(R.string.style_no_date_skipping)
                },
                fontFamily = UiFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (manualDate != null) Palette.Engrave else Palette.Problem,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AluButton(onClick = onSetDate, minHeight = 46.dp, contentPadding = PaddingValues(horizontal = 14.dp)) {
                    KeyLabel(stringResource(if (manualDate == null) R.string.style_no_date_set else R.string.style_no_date_change))
                }
                if (manualDate != null) {
                    AluButton(onClick = onSkipDate, minHeight = 46.dp, contentPadding = PaddingValues(horizontal = 14.dp)) {
                        KeyLabel(stringResource(R.string.style_no_date_skip))
                    }
                }
            }
        }
        if (unreadable > 0) {
            if (missing > 0) Spacer(Modifier.height(10.dp))
            HelpText(pluralStringResource(R.plurals.style_unreadable_note, unreadable, unreadable))
        }
        Spacer(Modifier.height(22.dp))
    }
    SectionLabel(stringResource(R.string.section_copy))
    Spacer(Modifier.height(6.dp))
    SlideSwitch(
        checked = settings.keepLocation,
        onCheckedChange = onKeepLocation,
        label = stringResource(R.string.style_location),
        body = stringResource(R.string.style_location_body),
    )
    Spacer(Modifier.height(18.dp))
    SectionLabel(stringResource(R.string.section_sound))
    Spacer(Modifier.height(6.dp))
    SlideSwitch(
        checked = clickOn,
        onCheckedChange = { Clicker.setEnabled(it) },
        label = stringResource(R.string.click_sound),
        body = stringResource(R.string.click_sound_body),
    )
    if (nothing) {
        Spacer(Modifier.height(10.dp))
        HelpText(stringResource(R.string.style_nothing), warn = true)
    }
    Spacer(Modifier.height(8.dp))
    EngravedRule(Modifier.fillMaxWidth())
}

// ---- Scene colours ------------------------------------------------------------------------

/** A dusk photo for light stamps: slate sky into dark ground. */
private val PhotoDark = Brush.verticalGradient(listOf(Color(0xFF4A5864), Color(0xFF2A2420), Color(0xFF1A1512)))
private val InstantWhite = Color(0xFFF4F1EA)
private val PrintWhite = Color(0xFFFBFAF6)
private val PaperInk = Color(0xFF2B2722)
private val FilmBase = Color(0xFF1B1714)
private val Sprocket = Color(0xFFD9DCE0)
