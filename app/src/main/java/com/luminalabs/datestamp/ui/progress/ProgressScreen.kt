package com.luminalabs.datestamp.ui.progress

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.monetize.AdRect
import com.luminalabs.datestamp.ui.components.FilmCell
import com.luminalabs.datestamp.ui.components.LcdCounter
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily

/**
 * The darkroom: the one dark screen. The photo being stamped sits in a film frame, the
 * LCD counts finished frames, a thin orange line shows the rest. Leaving is safe (the
 * work runs in a foreground service), so Back sends the app to the background instead
 * of stopping anything; only the Stop plate stops the batch.
 *
 * Free users see one ad here (a fixed 300 x 250 space, labelled), because this is the
 * one moment they wait with nothing to do.
 */
@Composable
fun ProgressScreen(state: StampJob.State.Running, onStop: () -> Unit) {
    val activity = LocalContext.current as? Activity
    BackHandler { activity?.moveTaskToBack(true) }

    val fraction by animateFloatAsState(
        targetValue = if (state.total == 0) 0f else state.done.toFloat() / state.total,
        animationSpec = tween(Motion.SCREEN, easing = Motion.EaseOut),
        label = "batch-progress",
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Film)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.progress_kicker), style = LabelMono, color = Palette.EdgePrint)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.progress_title),
                fontFamily = SerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                color = Palette.OnFilm,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.progress_body), style = MaterialTheme.typography.bodyMedium, color = Palette.OnFilmMid)
        }

        Spacer(Modifier.height(24.dp))
        CurrentFrame(uri = state.current, frameNumber = (state.done + 1).coerceAtMost(state.total))

        Spacer(Modifier.height(20.dp))
        Row(
            Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LcdCounter(
                value = state.done,
                label = stringResource(R.string.progress_lcd_label),
                description = stringResource(R.string.cd_progress, state.done, state.total),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "/ " + state.total.toString().padStart(3, '0'),
                    style = LabelMono.copy(fontSize = 13.sp),
                    color = Palette.OnFilmMid,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Palette.Led,
                    trackColor = Palette.FilmLine,
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        PlateButton(
            onClick = onStop,
            enabled = !state.stopping,
            container = Palette.FilmRaised,
            content = Palette.OnFilm,
            outline = Palette.FilmLine,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        ) {
            Text(
                stringResource(if (state.stopping) R.string.progress_stopping else R.string.action_cancel),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Spacer(Modifier.height(28.dp))
        AdRect(labelColor = Palette.OnFilmLow)
    }
}

/** The frame in the enlarger: crossfades from one photo to the next like a print developing. */
@Composable
private fun CurrentFrame(uri: Uri?, frameNumber: Int) {
    val context = LocalContext.current
    FilmCell(
        frameNumber = frameNumber,
        edgeNote = null,
        edgeNoteColor = Palette.EdgePrint,
        modifier = Modifier.width(220.dp),
    ) {
        Crossfade(
            targetState = uri,
            animationSpec = tween(Motion.SCREEN, easing = Motion.EaseOut),
            label = "current-frame",
        ) { u ->
            Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).background(Palette.FilmRaised)) {
                if (u != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(u).size(660).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
