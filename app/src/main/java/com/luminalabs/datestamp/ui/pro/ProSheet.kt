package com.luminalabs.datestamp.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.monetize.Entitlements
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.style.LookSample
import com.luminalabs.datestamp.ui.style.lookName
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily

/**
 * The one place Pro is sold. Opens only when the user asks (menu, a Pro look, the quiet
 * row on the done screen); never on launch, never on a timer. Shows the three looks it
 * unlocks in their own type, the price from Google Play, and a restore link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProSheet(
    isPro: Boolean,
    price: String?,
    busy: Boolean,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.PaperDeep,
        contentColor = Palette.Ink,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(stringResource(R.string.pro_kicker), style = LabelMono, color = Palette.EdgePrint)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.pro_title),
                fontFamily = SerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.pro_body), style = MaterialTheme.typography.bodyMedium, color = Palette.InkMid)

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StampLook.entries.filter { it.pro }.forEach { look ->
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (look.frame) Palette.PrintWhite else Palette.Film),
                            contentAlignment = Alignment.Center,
                        ) { LookSample(look, StampOrder.YMD) }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(lookName(look)).uppercase(),
                            style = LabelMono.copy(fontSize = 10.sp),
                            color = Palette.InkMid,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Point(stringResource(R.string.pro_point_ads))
            Point(stringResource(R.string.pro_point_looks))
            Point(stringResource(R.string.pro_point_support))
            Spacer(Modifier.height(24.dp))

            if (isPro) {
                Text(
                    stringResource(R.string.pro_owned),
                    fontFamily = SerifFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 22.sp,
                    color = Palette.Ink,
                )
            } else {
                PlateButton(onClick = onBuy, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (busy) stringResource(R.string.pro_buy_loading)
                        else stringResource(R.string.pro_buy, price ?: Entitlements.PRO_FALLBACK_PRICE),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onRestore, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.pro_restore), color = Palette.InkMid)
                }
            }
        }
    }
}

@Composable
private fun Point(text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 10.dp, height = 2.dp).background(Palette.EdgePrint))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Palette.Ink)
    }
}
