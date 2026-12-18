package com.luminalabs.datestamp.ui.style

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.stamp.DateStyle
import com.luminalabs.datestamp.stamp.FontGroup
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
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.CameraBack
import com.luminalabs.datestamp.ui.components.LcdCounter
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.components.Tray
import com.luminalabs.datestamp.ui.components.paperGrain
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.components.rememberGrain
import com.luminalabs.datestamp.ui.components.sprocketRow
import com.luminalabs.datestamp.ui.pick.DateLabels
import com.luminalabs.datestamp.ui.pick.DateState
import com.luminalabs.datestamp.ui.pick.PickedPhoto
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily
import kotlinx.coroutines.flow.collectLatest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * Screen 2: design the stamp. The loupe stays on top and shows the photo rendered by the
 * same code that writes the copies, so what you see is what you get. Below it an editor
 * with one tab per part (look, font, color, effect, date, place, frame, file), like the
 * adjust panel of a photo editor: change a part, see it on the photo at once.
 *
 * Pro parts can be tried freely. While any part in use is Pro, the stamp button becomes
 * the unlock button, and a strip above it names those parts and offers the free version.
 */
@Composable
fun StyleScreen(
    photos: List<PickedPhoto>,
    viewModel: StyleViewModel,
    isPro: Boolean,
    menu: MenuActions,
    onBack: () -> Unit,
    onStamp: (List<StampItem>, StampSettings) -> Unit,
    onUnlock: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val manualDate by viewModel.manualDate.collectAsStateWithLifecycle()
    val grain = rememberGrain()

    val viewable = remember(photos) { photos.filter { it.date is DateState.Found || it.date is DateState.Missing } }
    val missing = photos.count { it.date is DateState.Missing }
    val unreadable = photos.count { it.date is DateState.Unreadable }
    val items = remember(photos, manualDate) { viewModel.itemsFor(photos) }
    val locked = settings.needsPro && !isPro
    var tab by rememberSaveable { mutableStateOf(EditorTab.LOOK) }
    var askDate by rememberSaveable { mutableStateOf(false) }
    val update: ((StampSettings) -> StampSettings) -> Unit = viewModel::update

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Paper)
            .paperGrain(grain),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp)
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = Palette.Ink)
            }
            Text(
                text = stringResource(R.string.style_title),
                fontFamily = SerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 28.sp,
                color = Palette.Ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            AppMenu(menu)
        }

        Loupe(viewable, settings, manualDate, viewModel, Modifier.weight(0.9f).fillMaxWidth())

        EditorTabs(
            selected = tab,
            alert = missing > 0 && manualDate == null,
            onSelect = { tab = it },
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                fadeIn(tween(Motion.SMALL, easing = Motion.EaseOut)) togetherWith
                    fadeOut(tween(Motion.PRESS, easing = Motion.EaseOut))
            },
            label = "editor",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { current ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                when (current) {
                    EditorTab.LOOK -> LookPanel(settings, isPro) { look -> update { it.withLook(look) } }
                    EditorTab.FONT -> FontPanel(settings, isPro) { f -> update { it.copy(font = f) } }
                    EditorTab.COLOR -> ColorPanel(settings, isPro) { c -> update { it.copy(color = c) } }
                    EditorTab.EFFECT -> EffectPanel(settings, isPro, update)
                    EditorTab.DATE -> DatePanel(settings, update)
                    EditorTab.PLACE -> PlacePanel(settings, update)
                    EditorTab.FRAME -> FramePanel(settings, isPro) { f -> update { it.copy(frame = f) } }
                    EditorTab.FILE -> FilePanel(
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
        }

        if (locked) {
            ProStrip(settings, onFree = { update { it.withoutPro() } })
        }

        CameraBack {
            LcdCounter(
                value = items.size,
                label = stringResource(R.string.style_lcd_label),
                description = stringResource(R.string.cd_to_stamp, items.size),
            )
            PlateButton(
                onClick = { if (locked) onUnlock() else onStamp(items, settings) },
                enabled = items.isNotEmpty(),
                container = if (locked) Palette.FilmRaised else Palette.Paper,
                content = if (locked) Palette.OnFilm else Palette.Ink,
                outline = if (locked) Palette.EdgePrint else null,
                modifier = Modifier.weight(1f),
                padding = PaddingValues(horizontal = 14.dp),
            ) {
                if (locked) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_unlock_look), style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        pluralStringResource(R.plurals.action_stamp, items.size, items.size),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    if (askDate) {
        ManualDateDialog(
            initial = manualDate,
            onPick = { viewModel.setManualDate(it); askDate = false },
            onDismiss = { askDate = false },
        )
    }
}

private enum class EditorTab(val label: Int) {
    LOOK(R.string.tab_look),
    FONT(R.string.tab_font),
    COLOR(R.string.tab_color),
    EFFECT(R.string.tab_effect),
    DATE(R.string.tab_date),
    PLACE(R.string.tab_place),
    FRAME(R.string.tab_frame),
    FILE(R.string.tab_file),
}

// ---- Loupe (live preview) ---------------------------------------------------------------

@Composable
private fun Loupe(
    photos: List<PickedPhoto>,
    settings: StampSettings,
    manualDate: LocalDate?,
    viewModel: StyleViewModel,
    modifier: Modifier,
) {
    Column(modifier) {
        if (photos.isEmpty()) return@Column
        val pager = rememberPagerState { photos.size }
        val context = LocalContext.current
        val latest by rememberUpdatedState(settings)
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth().weight(1f),
            key = { photos[it].key },
        ) { page ->
            val photo = photos[page]
            val (date, hasTime) = when (val d = photo.date) {
                is DateState.Found -> d.date.local to true
                else -> manualDate?.atTime(12, 0) to false
            }
            // A slider drag changes the settings many times a second. collectLatest drops the
            // renders that are already out of date, so the preview keeps up with the finger.
            val preview by produceState<Bitmap?>(null, photo.uri, date, hasTime, page) {
                snapshotFlow { latest }.collectLatest { s ->
                    value = viewModel.preview(photo.uri, date, hasTime, s, frameNumber = page + 1)
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(Palette.Film)
                    .semantics {
                        contentDescription = context.getString(R.string.cd_preview, page + 1, photos.size)
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Swap the rendered frame without a flash: the old one stays until the new is ready.
                Crossfade(
                    targetState = preview,
                    animationSpec = tween(150, easing = Motion.EaseOut),
                    label = "loupe",
                ) { bmp ->
                    if (bmp != null) {
                        Image(
                            bitmap = remember(bmp) { bmp.asImageBitmap() },
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                        )
                    }
                }
                if (date == null) {
                    Text(
                        stringResource(R.string.style_no_date_skipping).uppercase(),
                        style = LabelMono,
                        color = Palette.ProblemLed,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                            .background(Palette.Film.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val current = photos.getOrNull(pager.currentPage)
        Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.style_preview_counter, pager.currentPage + 1, photos.size),
                style = LabelMono,
                color = Palette.EdgePrint,
            )
            Spacer(Modifier.width(12.dp))
            val caption = when (val d = current?.date) {
                is DateState.Found -> DateLabels.short(context, d.date.local) +
                    if (d.date.source.isEstimate) " · " + stringResource(R.string.edge_est) else ""
                DateState.Missing -> manualDate?.let { DateLabels.short(context, it.atTime(12, 0)) }
                    ?: stringResource(R.string.edge_no_date)
                else -> ""
            }
            Text(caption, style = MaterialTheme.typography.bodySmall, color = Palette.InkMid, maxLines = 1)
        }
    }
}

// ---- Tabs -------------------------------------------------------------------------------

/** Mono caps tabs with an ink rule under the open one, like the tabs of a lab order pad. */
@Composable
private fun EditorTabs(selected: EditorTab, alert: Boolean, onSelect: (EditorTab) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .selectableGroup(),
        ) {
            EditorTab.entries.forEach { tab ->
                val on = tab == selected
                val color by animateColorAsState(
                    if (on) Palette.Ink else Palette.InkLow,
                    tween(Motion.SMALL, easing = Motion.EaseOut),
                    label = "tab",
                )
                val name = stringResource(tab.label)
                val dot = tab == EditorTab.FILE && alert
                val description = if (dot) stringResource(R.string.cd_tab_alert, name) else name
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) })
                        .semantics { contentDescription = description }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(Modifier.clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically) {
                        Text(name.uppercase(), style = LabelMono.copy(fontSize = 12.sp), color = color)
                        if (dot) {
                            Spacer(Modifier.width(5.dp))
                            Box(Modifier.size(6.dp).background(Palette.Problem, CircleShape))
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (on) Palette.Ink else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.PaperEdge))
    }
}

// ---- Look -------------------------------------------------------------------------------

@Composable
private fun LookPanel(settings: StampSettings, isPro: Boolean, onSelect: (StampLook) -> Unit) {
    val current = settings.look
    PanelNote(stringResource(if (current == null) R.string.look_custom_note else R.string.look_note))
    Spacer(Modifier.height(12.dp))
    Grid(StampLook.entries, columns = 3, spacing = 10.dp, modifier = Modifier.selectableGroup()) { look ->
        LookTile(
            look = look,
            order = settings.order,
            selected = look == current,
            locked = look.pro && !isPro,
            onClick = { onSelect(look) },
        )
    }
}

/**
 * One preset. TalkBack hears its name ("Bloom, Pro") and whether it is chosen; the sample
 * digits on the tile ("'98 7 24") are hidden from it.
 */
@Composable
private fun LookTile(look: StampLook, order: StampOrder, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val name = stringResource(lookName(look))
    val description = if (look.pro) stringResource(R.string.cd_pro_item, name) else name
    val sample = remember(look, order) { look.settings.copy(order = order) }
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        Column(Modifier.clearAndSetSemantics { }) {
            Selectable(selected) {
                SampleScene(sample, Modifier.fillMaxWidth().height(70.dp))
                if (look.pro) ProTag(locked, Modifier.align(Alignment.TopStart))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                name.uppercase(),
                style = LabelMono.copy(fontSize = 10.sp),
                color = if (selected) Palette.Ink else Palette.InkMid,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A tiny photo with the stamp on it: a dusk gradient under light stamps, a pale one under
 * dark stamps, a white border with the date in its foot for paper frames, black film with
 * sprocket holes for the negative.
 */
@Composable
internal fun SampleScene(settings: StampSettings, modifier: Modifier, maxFontSize: TextUnit = 13.sp) {
    val drawn = remember(settings) { settings.normalized().drawn() }
    val text = remember(drawn.font, drawn.style, drawn.order) { sampleText(drawn.font, drawn.style, drawn.order) }
    val fontSize = (150f / text.length.coerceAtLeast(1)).coerceIn(8f, maxFontSize.value).sp
    when {
        drawn.frame.paper -> Column(
            modifier
                .clip(RoundedCornerShape(3.dp))
                .background(if (drawn.frame == StampFrame.INSTANT) InstantWhite else Palette.PrintWhite)
                .padding(start = 6.dp, end = 6.dp, top = 6.dp),
        ) {
            Box(Modifier.fillMaxWidth().weight(1f).background(PhotoDark))
            Box(
                Modifier.fillMaxWidth().height(if (drawn.frame == StampFrame.INSTANT) 24.dp else 18.dp),
                contentAlignment = BiasAlignment(drawn.position.h.toFloat(), 0f),
            ) { StampSample(settings, fontSize * 0.85f) }
        }
        drawn.frame == StampFrame.NEGATIVE -> Box(
            modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Palette.Film)
                .drawBehind {
                    sprocketRow(5.dp.toPx(), LightTable)
                    sprocketRow(size.height - 5.dp.toPx(), LightTable)
                }
                .padding(vertical = 11.dp, horizontal = 4.dp),
        ) {
            Box(
                Modifier.fillMaxSize().background(PhotoDark).padding(5.dp),
                contentAlignment = BiasAlignment(drawn.position.h.toFloat(), drawn.position.v.toFloat()),
            ) { StampSample(settings, fontSize * 0.85f) }
        }
        else -> Box(
            modifier
                .clip(RoundedCornerShape(3.dp))
                .background(if (StampColors.luminance(drawn.color) < 0.2) PhotoLight else PhotoDark)
                .padding(7.dp),
            contentAlignment = BiasAlignment(drawn.position.h.toFloat(), drawn.position.v.toFloat()),
        ) { StampSample(settings, fontSize) }
    }
}

// ---- Font -------------------------------------------------------------------------------

@Composable
private fun FontPanel(settings: StampSettings, isPro: Boolean, onSelect: (StampFont) -> Unit) {
    Column(Modifier.selectableGroup()) {
        FontGroup.entries.forEachIndexed { index, group ->
            if (index > 0) Spacer(Modifier.height(18.dp))
            PanelLabel(stringResource(fontGroupName(group)))
            Spacer(Modifier.height(8.dp))
            Grid(StampFont.entries.filter { it.group == group }, columns = 3, spacing = 8.dp) { font ->
                FontChip(font, selected = font == settings.font, locked = font.pro && !isPro) { onSelect(font) }
            }
        }
    }
}

@Composable
private fun FontChip(font: StampFont, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val name = stringResource(fontName(font))
    val description = if (font.pro) stringResource(R.string.cd_pro_item, name) else name
    val text = remember(font) { sampleText(font, DateStyle.SHORT_DOTS.fallbackFor(font), StampOrder.YMD) }
    val bg by animateColorAsState(
        if (selected) Palette.Ink else Palette.PrintWhite,
        tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "font-bg",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .pressScale(interaction)
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .border(1.dp, if (selected) Palette.Ink else Palette.PaperEdge, MaterialTheme.shapes.small)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clearAndSetSemantics { }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text,
                fontFamily = stampFamily(font),
                fontWeight = FontWeight(font.weight),
                fontSize = if (font.segment) 15.sp else 17.sp,
                letterSpacing = font.tracking.em,
                color = if (selected) Palette.Paper else Palette.Ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Text(
                name.uppercase(),
                style = LabelMono.copy(fontSize = 9.sp, lineHeight = 11.sp),
                color = if (selected) Palette.OnFilmMid else Palette.InkMid,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (locked) LockMark(Modifier.align(Alignment.TopEnd), onDark = selected)
    }
}

// ---- Color ------------------------------------------------------------------------------

@Composable
private fun ColorPanel(settings: StampSettings, isPro: Boolean, onSelect: (Long) -> Unit) {
    val swatches: List<Swatch?> = remember { StampColors.FREE + StampColors.PRO + null }
    val isCustom = StampColors.swatchOf(settings.color) == null
    // Start the sliders at the colour in use, so a tap on Custom begins near it.
    val start = remember { StampColors.hueShadeOf(settings.color) }
    var hue by remember { mutableFloatStateOf(start.first) }
    var shade by remember { mutableFloatStateOf(start.second) }

    if (settings.inkOnPaper) {
        PanelNote(stringResource(R.string.ink_on_paper_note), warn = true)
        Spacer(Modifier.height(12.dp))
    }
    Grid(swatches, columns = 6, spacing = 6.dp, modifier = Modifier.selectableGroup()) { swatch ->
        if (swatch != null) {
            SwatchDot(swatch, selected = swatch.color == settings.color, locked = !StampColors.isFree(swatch.color) && !isPro) {
                onSelect(swatch.color)
            }
        } else {
            CustomDot(selected = isCustom, locked = !isPro) { onSelect(StampColors.custom(hue, shade)) }
        }
    }
    if (isCustom) {
        Spacer(Modifier.height(18.dp))
        PanelLabel(stringResource(R.string.color_hue))
        GradientSlider(
            value = hue,
            range = 0f..360f,
            brush = remember { Brush.horizontalGradient((0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }) },
            description = stringResource(R.string.color_hue),
        ) { hue = it; onSelect(StampColors.custom(hue, shade)) }
        Spacer(Modifier.height(12.dp))
        PanelLabel(stringResource(R.string.color_shade))
        GradientSlider(
            value = shade,
            range = 0f..1f,
            brush = Brush.horizontalGradient(listOf(0f, 0.5f, 1f).map { Color(StampColors.custom(hue, it)) }),
            description = stringResource(R.string.color_shade),
        ) { shade = it; onSelect(StampColors.custom(hue, shade)) }
    }
}

@Composable
private fun SwatchDot(swatch: Swatch, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val name = stringResource(colorName(swatch.id))
    val description = if (!StampColors.isFree(swatch.color)) stringResource(R.string.cd_pro_item, name) else name
    DotFrame(selected, description, onClick) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(swatch.color), CircleShape)
                .border(1.dp, Palette.Ink.copy(alpha = 0.18f), CircleShape),
        )
        if (locked) LockMark(Modifier.align(Alignment.Center), onDark = StampColors.luminance(swatch.color) < 0.4)
    }
}

@Composable
private fun CustomDot(selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val name = stringResource(R.string.color_custom)
    DotFrame(selected, stringResource(R.string.cd_pro_item, name), onClick) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.sweepGradient((0..6).map { Color.hsv((it * 60f) % 360f, 0.85f, 1f) }), CircleShape),
        )
        if (locked) LockMark(Modifier.align(Alignment.Center), onDark = true)
    }
}

/** A round swatch in its touch cell, with an ink ring around the chosen one. */
@Composable
private fun DotFrame(selected: Boolean, description: String, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val ring by animateColorAsState(
        if (selected) Palette.Ink else Color.Transparent,
        tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "ring",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pressScale(interaction, pressed = 0.92f)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .border(2.dp, ring, CircleShape)
            .padding(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().clearAndSetSemantics { }, content = content)
    }
}

/** A slider over a colour ramp: the ramp is the track, the thumb is ink. */
@Composable
private fun GradientSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    brush: Brush,
    description: String,
    onChange: (Float) -> Unit,
) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(10.dp)
                .background(brush, RoundedCornerShape(5.dp))
                .border(1.dp, Palette.Ink.copy(alpha = 0.12f), RoundedCornerShape(5.dp)),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Palette.Ink,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        )
    }
}

// ---- Effect -----------------------------------------------------------------------------

@Composable
private fun EffectPanel(settings: StampSettings, isPro: Boolean, update: ((StampSettings) -> StampSettings) -> Unit) {
    if (settings.inkOnPaper) {
        PanelNote(stringResource(R.string.ink_on_paper_note), warn = true)
        Spacer(Modifier.height(12.dp))
    }
    Grid(StampEffect.entries, columns = 4, spacing = 8.dp, modifier = Modifier.selectableGroup()) { effect ->
        EffectTile(
            sample = settings.copy(effect = effect, frame = StampFrame.NONE, position = StampPosition.CENTER),
            effect = effect,
            selected = effect == settings.effect,
            locked = effect.pro && !isPro,
        ) { update { it.copy(effect = effect) } }
    }
    Spacer(Modifier.height(20.dp))
    LabeledSlider(
        label = stringResource(R.string.effect_strength),
        value = settings.opacity,
        range = StampSettings.MIN_OPACITY..1f,
        valueText = "${(settings.opacity * 100).roundToInt()} %",
    ) { v -> update { it.copy(opacity = v) } }
}

@Composable
private fun EffectTile(sample: StampSettings, effect: StampEffect, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val name = stringResource(effectName(effect))
    val description = if (effect.pro) stringResource(R.string.cd_pro_item, name) else name
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Column(Modifier.clearAndSetSemantics { }) {
            Selectable(selected) {
                SampleScene(sample, Modifier.fillMaxWidth().height(54.dp), maxFontSize = 12.sp)
                if (locked) LockMark(Modifier.align(Alignment.TopEnd), onDark = true)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                name.uppercase(),
                style = LabelMono.copy(fontSize = 10.sp),
                color = if (selected) Palette.Ink else Palette.InkMid,
                maxLines = 1,
            )
        }
    }
}

// ---- Date -------------------------------------------------------------------------------

@Composable
private fun DatePanel(settings: StampSettings, update: ((StampSettings) -> StampSettings) -> Unit) {
    val font = settings.font
    PanelLabel(stringResource(R.string.date_heading_format))
    Spacer(Modifier.height(8.dp))
    Grid(DateStyle.entries, columns = 2, spacing = 8.dp, modifier = Modifier.selectableGroup()) { style ->
        FormatChip(
            text = remember(font, style, settings.order) { sampleText(font, style, settings.order) },
            font = font,
            name = stringResource(styleName(style)),
            selected = style == settings.style,
            enabled = style.supportedBy(font),
        ) { update { it.copy(style = style) } }
    }
    if (DateStyle.entries.any { !it.supportedBy(font) }) {
        Spacer(Modifier.height(8.dp))
        PanelNote(stringResource(R.string.date_style_limited, stringResource(fontName(font))))
    }

    if (settings.style.usesOrder) {
        Spacer(Modifier.height(18.dp))
        PanelLabel(stringResource(R.string.style_order))
        Spacer(Modifier.height(8.dp))
        Segmented(
            options = StampOrder.entries,
            selected = settings.order,
            label = { stringResource(orderLabel(it)) },
            description = { stringResource(orderDescription(it)) },
            onSelect = { o -> update { it.copy(order = o) } },
        )
    }

    Spacer(Modifier.height(18.dp))
    PanelLabel(stringResource(R.string.style_time))
    Spacer(Modifier.height(8.dp))
    Segmented(
        options = TimeMode.entries,
        selected = settings.time,
        label = { stringResource(timeName(it)) },
        onSelect = { t -> update { it.copy(time = t) } },
    )
    Spacer(Modifier.height(6.dp))
    PanelNote(stringResource(R.string.style_time_body))
    if (settings.time != TimeMode.OFF) {
        SwitchRow(
            title = stringResource(R.string.time_12h),
            body = stringResource(if (font.letters) R.string.time_12h_body else R.string.time_12h_no_letters),
            checked = settings.hour12 && font.letters,
            enabled = font.letters,
            onChange = { v -> update { it.copy(hour12 = v) } },
        )
    }
}

@Composable
private fun FormatChip(text: String, font: StampFont, name: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        if (selected) Palette.Ink else Palette.PrintWhite,
        tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "format-bg",
    )
    val description = if (enabled) name else stringResource(R.string.cd_unavailable, name)
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .pressScale(interaction)
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .border(1.dp, if (selected) Palette.Ink else Palette.PaperEdge, MaterialTheme.shapes.small)
            .selectable(
                selected = selected,
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column(Modifier.clearAndSetSemantics { }) {
            Text(
                text,
                fontFamily = stampFamily(font),
                fontWeight = FontWeight(font.weight),
                fontSize = 15.sp,
                letterSpacing = font.tracking.em,
                color = if (selected) Palette.Paper else Palette.Ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                name.uppercase(),
                style = LabelMono.copy(fontSize = 9.sp, lineHeight = 11.sp),
                color = if (selected) Palette.OnFilmMid else Palette.InkMid,
                maxLines = 1,
            )
        }
    }
}

// ---- Place ------------------------------------------------------------------------------

@Composable
private fun PlacePanel(settings: StampSettings, update: ((StampSettings) -> StampSettings) -> Unit) {
    val paper = settings.frame.paper
    Row(verticalAlignment = Alignment.Top) {
        PositionPicker(settings.position, paper) { p -> update { it.copy(position = p) } }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            PanelLabel(stringResource(positionName(settings.position)))
            Spacer(Modifier.height(6.dp))
            PanelNote(stringResource(if (paper) R.string.place_paper_note else R.string.place_note))
        }
    }
    Spacer(Modifier.height(18.dp))
    LabeledSlider(
        label = stringResource(R.string.place_size),
        value = settings.size,
        range = StampSettings.MIN_SIZE..StampSettings.MAX_SIZE,
        valueText = "${(settings.size / StampSettings.DEFAULT_SIZE * 100).roundToInt()} %",
    ) { v -> update { it.copy(size = v) } }
    Spacer(Modifier.height(8.dp))
    LabeledSlider(
        label = stringResource(R.string.place_margin),
        value = settings.margin,
        range = StampSettings.MIN_MARGIN..StampSettings.MAX_MARGIN,
        valueText = "${(settings.margin * 1000).roundToInt() / 10f} %",
        enabled = !paper,
    ) { v -> update { it.copy(margin = v) } }
    Spacer(Modifier.height(4.dp))
    TextButton(
        onClick = {
            update {
                it.copy(
                    size = StampSettings.DEFAULT_SIZE,
                    margin = StampSettings.DEFAULT_MARGIN,
                    position = StampPosition.BOTTOM_RIGHT,
                )
            }
        },
    ) { Text(stringResource(R.string.place_reset), color = Palette.InkMid) }
}

/**
 * A small photo with nine targets: touch where the stamp goes. On a paper border the date
 * sits in the foot, so only left, centre and right count and only the bottom row lights.
 */
@Composable
private fun PositionPicker(selected: StampPosition, paper: Boolean, onSelect: (StampPosition) -> Unit) {
    Column(
        Modifier
            .size(width = 150.dp, height = 112.dp)
            .background(Palette.Film, MaterialTheme.shapes.small)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        (-1..1).forEach { v ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                (-1..1).forEach { h ->
                    val position = StampPosition.entries.first { it.h == h && it.v == v }
                    val target = if (paper) StampPosition.entries.first { it.h == h && it.v == 1 } else position
                    val active = if (paper) selected.h == h && v == 1 else selected == position
                    val dim = paper && v != 1
                    val label = stringResource(positionName(target))
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(target) })
                            .semantics { contentDescription = label }
                            .padding(6.dp),
                        contentAlignment = BiasAlignment(h.toFloat(), v.toFloat()),
                    ) {
                        Box(
                            Modifier
                                .size(width = 22.dp, height = 5.dp)
                                .background(
                                    when {
                                        active -> Palette.Led
                                        dim -> Palette.FilmLine.copy(alpha = 0.4f)
                                        else -> Palette.FilmLine
                                    },
                                    RoundedCornerShape(1.dp),
                                ),
                        )
                    }
                }
            }
        }
    }
}

// ---- Frame ------------------------------------------------------------------------------

@Composable
private fun FramePanel(settings: StampSettings, isPro: Boolean, onSelect: (StampFrame) -> Unit) {
    Grid(StampFrame.entries, columns = 4, spacing = 8.dp, modifier = Modifier.selectableGroup()) { frame ->
        FrameTile(frame, selected = frame == settings.frame, locked = frame.pro && !isPro) { onSelect(frame) }
    }
    Spacer(Modifier.height(14.dp))
    PanelNote(stringResource(R.string.frame_note))
    if (settings.inkOnPaper) {
        Spacer(Modifier.height(10.dp))
        PanelNote(stringResource(R.string.ink_on_paper_note), warn = true)
    }
}

@Composable
private fun FrameTile(frame: StampFrame, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val name = stringResource(frameName(frame))
    val description = if (frame.pro) stringResource(R.string.cd_pro_item, name) else name
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Column(Modifier.clearAndSetSemantics { }) {
            Selectable(selected) {
                FrameThumb(frame, Modifier.fillMaxWidth().aspectRatio(0.82f))
                if (locked) {
                    LockMark(
                        Modifier.align(Alignment.TopEnd),
                        onDark = frame == StampFrame.NEGATIVE || frame == StampFrame.NONE,
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                name.uppercase(),
                style = LabelMono.copy(fontSize = 10.sp),
                color = if (selected) Palette.Ink else Palette.InkMid,
                maxLines = 1,
            )
        }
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
                drawRect(if (instant) InstantWhite else Palette.PrintWhite)
                drawRect(PhotoDark, Offset(side, side), Size(w - side * 2, h - side - foot))
                drawRoundRect(Palette.Ink, Offset(w - side - stamp.width, h - foot / 2 - stamp.height / 2), stamp, CornerRadius(1f))
            }
            StampFrame.NEGATIVE -> {
                drawRect(Palette.Film)
                val band = h * 0.16f
                drawRect(PhotoDark, Offset(w * 0.04f, band), Size(w * 0.92f, h - band * 2))
                val hole = Size(w * 0.08f, band * 0.42f)
                var x = w * 0.04f
                while (x + hole.width <= w) {
                    drawRoundRect(LightTable, Offset(x, band / 2 - hole.height / 2), hole, CornerRadius(2f))
                    drawRoundRect(LightTable, Offset(x, h - band / 2 - hole.height / 2), hole, CornerRadius(2f))
                    x += w * 0.17f
                }
                drawRoundRect(Palette.Led, Offset(w * 0.68f, h - band - h * 0.08f), stamp, CornerRadius(1f))
            }
        }
    }
}

// ---- File -------------------------------------------------------------------------------

@Composable
private fun FilePanel(
    settings: StampSettings,
    missing: Int,
    unreadable: Int,
    manualDate: LocalDate?,
    nothing: Boolean,
    onSetDate: () -> Unit,
    onSkipDate: () -> Unit,
    onKeepLocation: (Boolean) -> Unit,
) {
    if (missing > 0 || unreadable > 0) {
        PanelLabel(stringResource(R.string.style_heading_no_date))
        Spacer(Modifier.height(8.dp))
        NoDateTray(missing, unreadable, manualDate, onSet = onSetDate, onSkip = onSkipDate)
        Spacer(Modifier.height(18.dp))
    }
    PanelLabel(stringResource(R.string.style_heading_file))
    SwitchRow(
        title = stringResource(R.string.style_location),
        body = stringResource(R.string.style_location_body),
        checked = settings.keepLocation,
        onChange = onKeepLocation,
    )
    if (nothing) {
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.style_nothing), style = MaterialTheme.typography.bodyMedium, color = Palette.Problem)
    }
}

// ---- Pro strip --------------------------------------------------------------------------

/**
 * Shown while any part in use is Pro: names those parts and offers the nearest free
 * version, so the batch can go now. Quiet text on paper, not a banner.
 */
@Composable
private fun ProStrip(settings: StampSettings, onFree: () -> Unit) {
    val parts = buildList {
        if (settings.font.pro) add(stringResource(fontName(settings.font)))
        if (!StampColors.isFree(settings.color)) {
            add(stringResource(colorName(StampColors.swatchOf(settings.color)?.id ?: "")))
        }
        if (settings.effect.pro) add(stringResource(effectName(settings.effect)))
        if (settings.frame.pro) add(stringResource(frameName(settings.frame)))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.pro_parts, parts.joinToString(" · ")),
            style = MaterialTheme.typography.bodySmall,
            color = Palette.InkMid,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onFree) {
            Text(stringResource(R.string.pro_use_free), color = Palette.Ink, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ---- Small parts ------------------------------------------------------------------------

/** Lays [items] out in rows of [columns] equal cells. Plain rows, so it nests in a scrolling column. */
@Composable
private fun <T> Grid(
    items: List<T>,
    columns: Int,
    spacing: Dp,
    modifier: Modifier = Modifier,
    cell: @Composable (T) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { item -> Box(Modifier.weight(1f)) { cell(item) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A border that thickens around the chosen tile. */
@Composable
private fun Selectable(selected: Boolean, content: @Composable BoxScope.() -> Unit) {
    val border by animateColorAsState(
        targetValue = if (selected) Palette.Ink else Palette.PaperEdge,
        animationSpec = tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "tile-border",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .border(if (selected) 2.dp else 1.dp, border, MaterialTheme.shapes.small)
            .padding(if (selected) 4.dp else 3.dp),
        content = content,
    )
}

@Composable
private fun ProTag(locked: Boolean, modifier: Modifier) {
    Text(
        text = stringResource(R.string.style_pro_tag),
        style = LabelMono.copy(fontSize = 8.sp, lineHeight = 10.sp),
        color = if (locked) Palette.EdgePrint else Palette.OnFilmMid,
        modifier = modifier
            .padding(4.dp)
            .background(Palette.Film.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
            .border(1.dp, Palette.EdgePrint.copy(alpha = if (locked) 1f else 0.3f), RoundedCornerShape(2.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    )
}

@Composable
private fun LockMark(modifier: Modifier, onDark: Boolean) {
    Icon(
        Icons.Rounded.Lock,
        contentDescription = null,
        tint = if (onDark) Palette.OnFilm.copy(alpha = 0.85f) else Palette.InkMid,
        modifier = modifier.padding(4.dp).size(12.dp),
    )
}

@Composable
private fun PanelLabel(text: String) {
    Text(text.uppercase(), style = LabelMono, color = Palette.InkMid)
}

@Composable
private fun PanelNote(text: String, warn: Boolean = false) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = if (warn) Palette.Estimate else Palette.InkMid)
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    enabled: Boolean = true,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.alpha(if (enabled) 1f else 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PanelLabel(label)
            Spacer(Modifier.weight(1f))
            Text(valueText, style = LabelMono, color = Palette.Ink)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Palette.Ink,
                activeTrackColor = Palette.Ink,
                inactiveTrackColor = Palette.PaperEdge,
                disabledThumbColor = Palette.InkLow,
                disabledActiveTrackColor = Palette.InkLow,
                disabledInactiveTrackColor = Palette.PaperEdge,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        )
    }
}

/** A row of plates: one pressed in (ink), the others raised (paper). */
@Composable
private fun <T> Segmented(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    description: (@Composable (T) -> String)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .border(1.dp, Palette.PaperEdge, MaterialTheme.shapes.small)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { option ->
            val on = option == selected
            val bg by animateColorAsState(
                if (on) Palette.Ink else Color.Transparent,
                tween(Motion.SMALL, easing = Motion.EaseOut),
                label = "seg-bg",
            )
            val fg by animateColorAsState(
                if (on) Palette.Paper else Palette.InkMid,
                tween(Motion.SMALL, easing = Motion.EaseOut),
                label = "seg-fg",
            )
            val desc = description?.invoke(option)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(bg)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(option) })
                    .then(if (desc != null) Modifier.semantics { contentDescription = desc } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = LabelMono.copy(fontSize = 11.sp),
                    color = fg,
                    maxLines = 1,
                    modifier = if (desc != null) Modifier.clearAndSetSemantics { } else Modifier,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Palette.Ink)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = Palette.InkMid)
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Palette.Paper,
                checkedTrackColor = Palette.Ink,
                checkedBorderColor = Palette.Ink,
                uncheckedThumbColor = Palette.InkLow,
                uncheckedTrackColor = Palette.PaperDeep,
                uncheckedBorderColor = Palette.InkLow,
            ),
        )
    }
}

// ---- No-date photos ---------------------------------------------------------------------

@Composable
private fun NoDateTray(
    missing: Int,
    unreadable: Int,
    manualDate: LocalDate?,
    onSet: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    Tray(Modifier.fillMaxWidth()) {
        if (missing > 0) {
            Text(
                pluralStringResource(R.plurals.style_no_date_body, missing, missing),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (manualDate != null) {
                    stringResource(R.string.style_no_date_using, DateLabels.full(context, manualDate.atTime(12, 0)))
                } else {
                    stringResource(R.string.style_no_date_skipping)
                },
                style = LabelMono,
                color = if (manualDate != null) Palette.Ink else Palette.Problem,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlateButton(onClick = onSet, minHeight = 44.dp, padding = PaddingValues(horizontal = 16.dp)) {
                    Text(
                        stringResource(if (manualDate == null) R.string.style_no_date_set else R.string.style_no_date_change),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (manualDate != null) {
                    PlateButton(
                        onClick = onSkip,
                        container = Palette.PaperDeep,
                        content = Palette.Ink,
                        outline = Palette.InkLow,
                        minHeight = 44.dp,
                        padding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(stringResource(R.string.style_no_date_skip), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (unreadable > 0) {
            if (missing > 0) Spacer(Modifier.height(12.dp))
            Text(
                pluralStringResource(R.plurals.style_unreadable_note, unreadable, unreadable),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.InkMid,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualDateDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val today = remember { LocalDate.now() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        // The picker works in UTC midnights; no date after today can be a photo's.
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(today)
            override fun isSelectableYear(year: Int): Boolean = year in 1900..today.year
        },
    )
    val colors = DatePickerDefaults.colors(
        containerColor = Palette.PrintWhite,
        selectedDayContainerColor = Palette.Ink,
        selectedDayContentColor = Palette.Paper,
        todayDateBorderColor = Palette.EdgePrint,
        todayContentColor = Palette.Ink,
        selectedYearContainerColor = Palette.Ink,
        selectedYearContentColor = Palette.Paper,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onPick(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.ok), color = Palette.Ink) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Palette.InkMid) }
        },
        colors = colors,
    ) {
        DatePicker(state = state, colors = colors)
    }
}

// ---- Scene colours ----------------------------------------------------------------------

/** A dusk photo for light stamps: slate sky into dark ground. */
private val PhotoDark = Brush.verticalGradient(listOf(Color(0xFF4A5864), Color(0xFF2A2420), Color(0xFF1A1512)))

/** A pale daylight photo for dark stamps. */
private val PhotoLight = Brush.verticalGradient(listOf(Color(0xFFE6DED0), Color(0xFFC9BCA6)))

private val InstantWhite = Color(0xFFF4F1EA)
private val LightTable = Color(0xFFE9E2D2)
