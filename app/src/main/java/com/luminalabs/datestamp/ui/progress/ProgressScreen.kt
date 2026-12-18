package com.luminalabs.datestamp.ui.progress

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.ui.components.AluButton
import com.luminalabs.datestamp.ui.components.Bezel
import com.luminalabs.datestamp.ui.components.BlockBar
import com.luminalabs.datestamp.ui.components.BodyTopBar
import com.luminalabs.datestamp.ui.components.Dock
import com.luminalabs.datestamp.ui.components.HelpText
import com.luminalabs.datestamp.ui.components.KeyLabel
import com.luminalabs.datestamp.ui.components.LcdDigits
import com.luminalabs.datestamp.ui.components.LcdWindow
import com.luminalabs.datestamp.ui.components.LedDot
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.Osd
import com.luminalabs.datestamp.ui.components.brushedAlu
import com.luminalabs.datestamp.ui.components.rememberReducedMotion
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily

/**
 * The batch running: the photo being written sits on the camera screen, the card lamp
 * blinks like a 2000s camera saving to its card, the LCD counts copies and a block bar
 * shows the rest. Leaving is safe (the work runs in a foreground service), so Back sends
 * the app to the background; only Stop stops the batch.
 *
 * No ad on this screen: the user is waiting on their own photos, and an ad here would
 * sit next to Stop.
 */
@Composable
fun ProgressScreen(state: StampJob.State.Running, onStop: () -> Unit) {
    val activity = LocalContext.current as? Activity
    BackHandler { activity?.moveTaskToBack(true) }
    val fraction = if (state.total == 0) 0f else state.done.toFloat() / state.total
    val frame = (state.done + 1).coerceAtMost(state.total)

    Column(
        Modifier
            .fillMaxSize()
            .brushedAlu(),
    ) {
        BodyTopBar(title = stringResource(R.string.progress_title))

        Bezel(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CurrentPhoto(state.current)
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CardLamp(stopping = state.stopping)
                Spacer(Modifier.width(8.dp))
                Osd(stringResource(if (state.stopping) R.string.progress_stopping else R.string.progress_osd).uppercase())
            }
            Osd(
                "%03d / %03d".format(frame, state.total),
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                color = Palette.OsdMid,
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // One live region for the count, so TalkBack reads "12 of 100 photos stamped"
            // as it changes, without reading the digits and the bar as well.
            val spoken = pluralStringResource(R.plurals.cd_progress, state.total, state.done, state.total)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = spoken
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LcdWindow {
                    Row(verticalAlignment = Alignment.Bottom) {
                        LcdDigits(state.done.toString().padStart(3, '0'), fontSize = 26.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.progress_lcd_label),
                            style = EngravedLabel.copy(fontSize = 9.sp),
                            color = Palette.LcdInk,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "/ " + state.total.toString().padStart(3, '0'),
                        fontFamily = UiFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Palette.EngraveMid,
                    )
                    Spacer(Modifier.height(6.dp))
                    BlockBar(fraction, Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(10.dp))
            HelpText(stringResource(R.string.progress_body))
        }

        Dock {
            AluButton(
                onClick = onStop,
                enabled = !state.stopping,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 480.dp),
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    KeyLabel(stringResource(if (state.stopping) R.string.progress_stopping else R.string.action_cancel))
                }
            }
        }
    }
}

/** The photo being written. Crossfades from one to the next, like a camera review screen. */
@Composable
private fun CurrentPhoto(uri: Uri?) {
    val context = LocalContext.current
    Crossfade(
        targetState = uri,
        animationSpec = tween(Motion.SCREEN, easing = Motion.EaseOut),
        label = "current-photo",
        modifier = Modifier.fillMaxSize(),
    ) { u ->
        if (u != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(u).size(900).build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 30.dp, horizontal = 8.dp),
            )
        }
    }
}

/**
 * The card access lamp: blinks while copies are written (state, not decoration), steady
 * when reduced motion is on or the batch is stopping.
 */
@Composable
private fun CardLamp(stopping: Boolean) {
    val reduced = rememberReducedMotion()
    if (reduced || stopping) {
        LedDot(Palette.ProblemLed, lit = !stopping, size = 7.dp)
        return
    }
    val blink by rememberInfiniteTransition(label = "lamp").animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(420, easing = Motion.EaseInOut), RepeatMode.Reverse),
        label = "lamp-alpha",
    )
    LedDot(Palette.ProblemLed.copy(alpha = blink), lit = true, size = 7.dp)
}
