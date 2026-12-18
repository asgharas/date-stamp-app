package com.luminalabs.datestamp.ui.style

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.stamp.Face
import com.luminalabs.datestamp.stamp.StampCorner
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.stamp.StampSize
import com.luminalabs.datestamp.stamp.StampText
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.CameraBack
import com.luminalabs.datestamp.ui.components.FormHeading
import com.luminalabs.datestamp.ui.components.LcdCounter
import com.luminalabs.datestamp.ui.components.LedDateText
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.components.Tray
import com.luminalabs.datestamp.ui.components.paperGrain
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.components.rememberGrain
import com.luminalabs.datestamp.ui.pick.DateLabels
import com.luminalabs.datestamp.ui.pick.DateState
import com.luminalabs.datestamp.ui.pick.PickedPhoto
import com.luminalabs.datestamp.ui.theme.AlphaLedFontFamily
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.LedFontFamily
import com.luminalabs.datestamp.ui.theme.MonoFamily
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Screen 2: pick the look. The photo on the loupe is rendered by the same code that
 * writes the copies, so what you see here is what you get.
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
    val locked = settings.look.pro && !isPro
    var askDate by rememberSaveable { mutableStateOf(false) }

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

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Loupe(viewable, settings, manualDate, viewModel)
            Spacer(Modifier.height(18.dp))
            FormHeading(stringResource(R.string.style_heading_look), Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(12.dp))
            LookStrip(
                selected = settings.look,
                order = settings.order,
                isPro = isPro,
                onSelect = { look -> viewModel.update { it.copy(look = look) } },
            )
            Spacer(Modifier.height(22.dp))

            Column(Modifier.padding(horizontal = 20.dp)) {
                FormHeading(stringResource(R.string.style_heading_place))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CornerPicker(settings.corner, settings.look.frame) { c -> viewModel.update { it.copy(corner = c) } }
                    Spacer(Modifier.width(20.dp))
                    SizePicker(settings.size, Modifier.weight(1f)) { s -> viewModel.update { it.copy(size = s) } }
                }
                Spacer(Modifier.height(22.dp))

                FormHeading(stringResource(R.string.style_heading_format))
                AnimatedVisibility(
                    visible = settings.look.usesOrder,
                    enter = fadeIn(tween(Motion.SMALL, easing = Motion.EaseOut)) +
                        expandVertically(tween(Motion.SMALL, easing = Motion.EaseOut)),
                    exit = fadeOut(tween(Motion.PRESS, easing = Motion.EaseOut)) +
                        shrinkVertically(tween(Motion.SMALL, easing = Motion.EaseOut)),
                ) {
                    Column {
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.style_order), style = MaterialTheme.typography.bodyMedium, color = Palette.InkMid)
                        Spacer(Modifier.height(8.dp))
                        Segmented(
                            options = StampOrder.entries,
                            selected = settings.order,
                            label = { stringResource(orderLabel(it)) },
                            onSelect = { o -> viewModel.update { it.copy(order = o) } },
                        )
                    }
                }
                SwitchRow(
                    title = stringResource(R.string.style_time),
                    body = stringResource(R.string.style_time_body),
                    checked = settings.showTime,
                    onChange = { v -> viewModel.update { it.copy(showTime = v) } },
                )

                if (missing > 0 || unreadable > 0) {
                    Spacer(Modifier.height(22.dp))
                    FormHeading(stringResource(R.string.style_heading_no_date))
                    Spacer(Modifier.height(12.dp))
                    NoDateTray(
                        missing = missing,
                        unreadable = unreadable,
                        manualDate = manualDate,
                        onSet = { askDate = true },
                        onSkip = { viewModel.setManualDate(null) },
                    )
                }

                Spacer(Modifier.height(22.dp))
                FormHeading(stringResource(R.string.style_heading_file))
                SwitchRow(
                    title = stringResource(R.string.style_location),
                    body = stringResource(R.string.style_location_body),
                    checked = settings.keepLocation,
                    onChange = { v -> viewModel.update { it.copy(keepLocation = v) } },
                )
                if (items.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.style_nothing), style = MaterialTheme.typography.bodyMedium, color = Palette.Problem)
                }
                Spacer(Modifier.height(24.dp))
            }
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

// ---- Loupe (live preview) ---------------------------------------------------------------

@Composable
private fun Loupe(
    photos: List<PickedPhoto>,
    settings: StampSettings,
    manualDate: LocalDate?,
    viewModel: StyleViewModel,
) {
    if (photos.isEmpty()) return
    val pager = rememberPagerState { photos.size }
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val height = (maxWidth * 0.86f).coerceAtMost(440.dp)
        Column {
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth().height(height),
                key = { photos[it].key },
            ) { page ->
                val photo = photos[page]
                val (date, hasTime) = when (val d = photo.date) {
                    is DateState.Found -> d.date.local to true
                    else -> manualDate?.atTime(12, 0) to false
                }
                val preview by produceState<Bitmap?>(null, photo.uri, settings, date) {
                    value = viewModel.preview(photo.uri, date, hasTime, settings)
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
                                modifier = Modifier.fillMaxSize().padding(10.dp),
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
            Spacer(Modifier.height(10.dp))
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
}

// ---- Looks ------------------------------------------------------------------------------

@Composable
private fun LookStrip(selected: StampLook, order: StampOrder, isPro: Boolean, onSelect: (StampLook) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.selectableGroup(),
    ) {
        items(StampLook.entries, key = { it.id }) { look ->
            LookTile(
                look = look,
                order = order,
                selected = look == selected,
                locked = look.pro && !isPro,
                onClick = { onSelect(look) },
            )
        }
    }
}

@Composable
private fun LookTile(look: StampLook, order: StampOrder, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val name = stringResource(lookName(look))
    val border by animateColorAsState(
        targetValue = if (selected) Palette.Ink else Palette.PaperEdge,
        animationSpec = tween(Motion.SMALL, easing = Motion.EaseOut),
        label = "look-border",
    )
    val description = when {
        selected -> stringResource(R.string.cd_look_selected, name)
        look.pro -> stringResource(R.string.cd_look_pro, name)
        else -> name
    }
    Column(
        Modifier
            .width(112.dp)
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
        Box(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .border(if (selected) 2.dp else 1.dp, border, MaterialTheme.shapes.small)
                .padding(if (selected) 4.dp else 3.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (look.frame) Palette.PrintWhite else Palette.Film),
            contentAlignment = Alignment.Center,
        ) {
            LookSample(look, order)
            if (look.pro) {
                Text(
                    text = stringResource(R.string.style_pro_tag),
                    style = LabelMono.copy(fontSize = 8.sp, lineHeight = 10.sp),
                    color = if (locked) Palette.EdgePrint else Palette.OnFilmMid,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .background(Palette.Film.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                        .border(1.dp, Palette.EdgePrint.copy(alpha = if (locked) 1f else 0.3f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            name.uppercase(),
            style = LabelMono.copy(fontSize = 10.sp),
            color = if (selected) Palette.Ink else Palette.InkMid,
            maxLines = 1,
        )
    }
}

/** The look's own type on a sample date, drawn with the UI's copies of the stamp fonts. */
@Composable
internal fun LookSample(look: StampLook, order: StampOrder) {
    val text = remember(look, order) { StampText.of(look, order, false, StampText.SAMPLE) }
    val color = Color(look.color)
    when (look.face) {
        Face.SEGMENT7 -> LedDateText(text, fontSize = 13.sp, color = color, tick = false, ghost = false, fontFamily = LedFontFamily)
        Face.SEGMENT14 -> LedDateText(text, fontSize = 11.sp, color = color, tick = false, ghost = false, fontFamily = AlphaLedFontFamily)
        Face.MONO -> Text(text, fontFamily = MonoFamily, fontSize = 11.sp, color = color, maxLines = 1)
        Face.SERIF -> Text(text, fontFamily = SerifFamily, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = color, maxLines = 1)
    }
}

// ---- Placement --------------------------------------------------------------------------

/**
 * A small frame with a target in each corner: pick where the stamp goes by touching
 * that corner of a photo. On the lab-print look only left/right matters (the date sits
 * in the white foot), so the top corners dim.
 */
@Composable
private fun CornerPicker(selected: StampCorner, frame: Boolean, onSelect: (StampCorner) -> Unit) {
    Box(
        Modifier
            .size(width = 132.dp, height = 96.dp)
            .background(Palette.Film, MaterialTheme.shapes.small)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        StampCorner.entries.forEach { corner ->
            val active = corner == selected || (frame && corner.isStart == selected.isStart && !corner.isTop)
            val align = when (corner) {
                StampCorner.TOP_LEFT -> Alignment.TopStart
                StampCorner.TOP_RIGHT -> Alignment.TopEnd
                StampCorner.BOTTOM_LEFT -> Alignment.BottomStart
                StampCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
            }
            val label = stringResource(cornerLabel(corner))
            Box(
                Modifier
                    .align(align)
                    .size(width = 62.dp, height = 44.dp)
                    .selectable(
                        selected = corner == selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(if (frame) bottomOf(corner) else corner) },
                    )
                    .semantics { contentDescription = label },
                contentAlignment = align,
            ) {
                val dim = frame && corner.isTop
                Box(
                    Modifier
                        .padding(8.dp)
                        .size(width = 26.dp, height = 6.dp)
                        .background(
                            when {
                                active -> Palette.Led
                                dim -> Palette.FilmLine.copy(alpha = 0.5f)
                                else -> Palette.FilmLine
                            },
                            RoundedCornerShape(1.dp),
                        ),
                )
            }
        }
    }
}

private fun bottomOf(c: StampCorner) = if (c.isStart) StampCorner.BOTTOM_LEFT else StampCorner.BOTTOM_RIGHT

@Composable
private fun SizePicker(selected: StampSize, modifier: Modifier = Modifier, onSelect: (StampSize) -> Unit) {
    Column(modifier) {
        Segmented(
            options = StampSize.entries,
            selected = selected,
            label = { stringResource(sizeLabel(it)) },
            description = { stringResource(sizeDescription(it)) },
            onSelect = onSelect,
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
                Text(label(option), style = LabelMono.copy(fontSize = 12.sp), color = fg)
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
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

// ---- Labels -----------------------------------------------------------------------------

internal fun lookName(look: StampLook): Int = when (look) {
    StampLook.CLASSIC -> R.string.look_classic
    StampLook.RED -> R.string.look_red
    StampLook.AMBER -> R.string.look_amber
    StampLook.ALPHA -> R.string.look_alpha
    StampLook.TYPED -> R.string.look_typed
    StampLook.BLOOM -> R.string.look_bloom
    StampLook.SERIF -> R.string.look_serif
    StampLook.PRINT -> R.string.look_print
}

private fun cornerLabel(c: StampCorner): Int = when (c) {
    StampCorner.TOP_LEFT -> R.string.corner_tl
    StampCorner.TOP_RIGHT -> R.string.corner_tr
    StampCorner.BOTTOM_LEFT -> R.string.corner_bl
    StampCorner.BOTTOM_RIGHT -> R.string.corner_br
}

private fun sizeLabel(s: StampSize): Int = when (s) {
    StampSize.SMALL -> R.string.size_s
    StampSize.MEDIUM -> R.string.size_m
    StampSize.LARGE -> R.string.size_l
}

private fun sizeDescription(s: StampSize): Int = when (s) {
    StampSize.SMALL -> R.string.cd_size_s
    StampSize.MEDIUM -> R.string.cd_size_m
    StampSize.LARGE -> R.string.cd_size_l
}

private fun orderLabel(o: StampOrder): Int = when (o) {
    StampOrder.YMD -> R.string.order_ymd
    StampOrder.MDY -> R.string.order_mdy
    StampOrder.DMY -> R.string.order_dmy
}

