package com.luminalabs.datestamp.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.monetize.Entitlements
import com.luminalabs.datestamp.monetize.Rewarded
import com.luminalabs.datestamp.stamp.StampColors
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.components.AluButton
import com.luminalabs.datestamp.ui.components.AluSheet
import com.luminalabs.datestamp.ui.components.EngravedRule
import com.luminalabs.datestamp.ui.components.GlossButton
import com.luminalabs.datestamp.ui.components.KeyLabel
import com.luminalabs.datestamp.ui.components.LcdWindow
import com.luminalabs.datestamp.ui.components.LedDot
import com.luminalabs.datestamp.ui.style.MiniCamera
import com.luminalabs.datestamp.ui.style.StampSample
import com.luminalabs.datestamp.ui.style.cameraOf
import com.luminalabs.datestamp.ui.style.colorName
import com.luminalabs.datestamp.ui.style.effectName
import com.luminalabs.datestamp.ui.style.fontName
import com.luminalabs.datestamp.ui.style.frameName
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily

/** A batch that uses Pro parts and is waiting to be unlocked. */
data class UnlockRequest(val settings: StampSettings, val count: Int)

/**
 * The one place Pro is offered. Two ways in, both started by the user:
 *  - Stamp, with a Pro part in use ([request] set): three plain choices, in this order:
 *    watch one video for this one batch, buy Pro once, or switch to a free camera.
 *  - The menu or the done screen ([request] null): Pro only, with what it includes.
 *
 * No banner here, ever. The video was loaded when the Pro part was picked, so the video
 * key is normally ready at once; if not, it says so and keeps the tap ("wanted"), and the
 * app plays the video the moment it is ready.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnlockSheet(
    request: UnlockRequest?,
    isPro: Boolean,
    price: String?,
    busy: Boolean,
    video: Rewarded.State,
    videoWanted: Boolean,
    onWatch: () -> Unit,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onUseFree: () -> Unit,
    onDismiss: () -> Unit,
) {
    AluSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            if (request != null && !isPro) {
                BatchUnlock(request, price, busy, video, videoWanted, onWatch, onBuy, onUseFree)
            } else {
                ProOnly(isPro, price, busy, onBuy, onRestore)
            }
        }
    }
}

@Composable
private fun BatchUnlock(
    request: UnlockRequest,
    price: String?,
    busy: Boolean,
    video: Rewarded.State,
    videoWanted: Boolean,
    onWatch: () -> Unit,
    onBuy: () -> Unit,
    onUseFree: () -> Unit,
) {
    val model = cameraOf(request.settings.look)
    val camera = stringResource(model.name)
    Text(stringResource(R.string.unlock_kicker), style = EngravedLabel, color = Palette.EngraveMid)
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniCamera(model, Modifier.width(96.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                camera,
                fontFamily = UiFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                color = Palette.Engrave,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            // The date as this camera prints it, on a small dark screen.
            LcdWindow(Modifier.clearAndSetSemantics { }) {
                StampSample(request.settings.copy(frame = StampFrame.NONE), fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(
        pluralStringResource(R.plurals.unlock_body, request.count, request.count),
        fontFamily = UiFamily,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = Palette.Engrave,
    )
    val parts = proParts(request.settings)
    if (parts.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.unlock_parts_body, parts.joinToString(", ")),
            fontFamily = UiFamily,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = Palette.EngraveMid,
        )
    }

    // 1. One video, this batch only.
    Spacer(Modifier.height(18.dp))
    val waiting = videoWanted || video == Rewarded.State.LOADING
    val videoSub = when {
        waiting -> stringResource(R.string.unlock_video_loading)
        video == Rewarded.State.FAILED -> stringResource(R.string.unlock_video_none)
        else -> pluralStringResource(R.plurals.unlock_video_sub, request.count, request.count, camera)
    }
    GlossButton(
        title = stringResource(R.string.unlock_video),
        subtitle = videoSub,
        onClick = onWatch,
        enabled = !waiting && !busy,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        trailing = { LedDot(Palette.BlueLed, lit = video == Rewarded.State.READY, flare = 0.6f) },
    )

    // 2. Pro, once.
    Spacer(Modifier.height(10.dp))
    AluButton(onClick = onBuy, enabled = !busy, minHeight = 64.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(
                stringResource(R.string.unlock_buy),
                fontFamily = UiFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Palette.Engrave,
            )
            Text(
                stringResource(R.string.unlock_buy_sub),
                fontFamily = UiFamily,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                color = Palette.EngraveMid,
            )
        }
        Spacer(Modifier.width(10.dp))
        PriceTag(price ?: Entitlements.PRO_FALLBACK_PRICE)
    }

    // 3. Free camera.
    Spacer(Modifier.height(10.dp))
    AluButton(onClick = onUseFree, minHeight = 48.dp, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { KeyLabel(stringResource(R.string.unlock_free)) }
    }

    Spacer(Modifier.height(16.dp))
    EngravedRule(Modifier.fillMaxWidth())
    Spacer(Modifier.height(10.dp))
    Text(
        stringResource(R.string.unlock_footer),
        style = EngravedLabel.copy(fontSize = 9.sp),
        color = Palette.EngraveLow,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ProOnly(isPro: Boolean, price: String?, busy: Boolean, onBuy: () -> Unit, onRestore: () -> Unit) {
    Text(stringResource(R.string.pro_kicker), style = EngravedLabel, color = Palette.EngraveMid)
    Spacer(Modifier.height(6.dp))
    Text(
        stringResource(R.string.pro_title),
        fontFamily = UiFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        color = Palette.Engrave,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(6.dp))
    Text(stringResource(R.string.pro_body), fontFamily = UiFamily, fontSize = 15.sp, lineHeight = 21.sp, color = Palette.EngraveMid)
    Spacer(Modifier.height(14.dp))
    Point(stringResource(R.string.pro_point_ads))
    Point(stringResource(R.string.pro_point_looks))
    Point(stringResource(R.string.pro_point_support))
    Spacer(Modifier.height(18.dp))
    if (isPro) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LedDot(Palette.BlueLed, lit = true, flare = 0.6f)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.pro_owned), fontFamily = UiFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Palette.Engrave)
        }
    } else {
        GlossButton(
            title = if (busy) stringResource(R.string.pro_buy_loading)
            else stringResource(R.string.pro_buy, price ?: Entitlements.PRO_FALLBACK_PRICE),
            subtitle = stringResource(R.string.unlock_buy_sub),
            onClick = onBuy,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        AluButton(onClick = onRestore, minHeight = 46.dp, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { KeyLabel(stringResource(R.string.pro_restore)) }
        }
    }
}

@Composable
private fun Point(text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        LedDot(Palette.BlueLed, lit = true, size = 6.dp)
        Spacer(Modifier.width(12.dp))
        Text(text, fontFamily = UiFamily, fontSize = 14.5.sp, lineHeight = 20.sp, color = Palette.Engrave)
    }
}

/** The price on a small dark tag, LCD style. */
@Composable
private fun PriceTag(price: String) {
    Box(
        Modifier
            .background(Palette.Screen, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(price, fontFamily = UiFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Palette.Led)
    }
}

/** The Pro parts a batch uses, by name, in the order they appear in the editor. */
@Composable
private fun proParts(settings: StampSettings): List<String> = buildList {
    if (settings.font.pro) add(stringResource(fontName(settings.font)))
    if (!StampColors.isFree(settings.color)) {
        val swatch = StampColors.swatchOf(settings.color)
        add(if (swatch != null) stringResource(colorName(swatch.id)) else stringResource(R.string.section_mix))
    }
    if (settings.effect.pro) add(stringResource(effectName(settings.effect)))
    if (settings.frame.pro) add(stringResource(frameName(settings.frame)))
}
