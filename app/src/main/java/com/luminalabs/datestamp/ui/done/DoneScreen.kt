package com.luminalabs.datestamp.ui.done

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.monetize.AdBanner
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.FilmCell
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.PlateButton
import com.luminalabs.datestamp.ui.components.paperGrain
import com.luminalabs.datestamp.ui.components.rememberGrain
import com.luminalabs.datestamp.ui.theme.LabelMono
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.SerifFamily

/**
 * Back on the light table with the developed strip: every stamped copy as a frame, tap
 * one to open it. Share sends all of them at once. "Stamp a new batch" clears the table;
 * Back returns to the look screen with the same photos, to try another look.
 *
 * Free users get one banner, pinned at the very bottom under the actions, so it never
 * sits between the user and Share.
 */
@Composable
fun DoneScreen(
    result: StampJob.State.Finished,
    isPro: Boolean,
    menu: MenuActions,
    onBack: () -> Unit,
    onNewBatch: () -> Unit,
    onPro: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val grain = rememberGrain()
    val saved = result.saved
    val n = saved.size

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Paper)
            .paperGrain(grain),
    ) {
        Column(
            Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(if (result.stopped) R.string.done_stopped_kicker else R.string.done_kicker),
                    style = LabelMono,
                    color = if (result.stopped) Palette.Estimate else Palette.EdgePrint,
                    modifier = Modifier.weight(1f),
                )
                AppMenu(menu)
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    if (n > 0) pluralStringResource(R.plurals.done_title, n, n) else stringResource(R.string.done_none_title),
                    fontFamily = SerifFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    color = Palette.Ink,
                    modifier = Modifier.semantics { heading() },
                )
                if (n > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.done_saved_to), style = LabelMono, color = Palette.InkMid)
                }
            }

            if (n > 0) {
                Spacer(Modifier.height(20.dp))
                DevelopedStrip(saved, result.settings, onOpen = { openInGallery(context, it) })
            }

            Column(Modifier.padding(horizontal = 24.dp)) {
                if (result.failed > 0) {
                    Spacer(Modifier.height(16.dp))
                    Note(pluralStringResource(R.plurals.done_failed, result.failed, result.failed), problem = true)
                }
                if (result.skipped > 0) {
                    Spacer(Modifier.height(if (result.failed > 0) 6.dp else 16.dp))
                    Note(pluralStringResource(R.plurals.done_skipped, result.skipped, result.skipped), problem = false)
                }

                Spacer(Modifier.height(24.dp))
                if (n > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlateButton(onClick = { share(context, saved) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_share), style = MaterialTheme.typography.labelLarge)
                        }
                        PlateButton(
                            onClick = { openInGallery(context, saved.first()) },
                            container = Palette.PrintWhite,
                            content = Palette.Ink,
                            outline = Palette.PaperEdge,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.action_open_gallery), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                PlateButton(
                    onClick = onNewBatch,
                    container = if (n > 0) Palette.PaperDeep else Palette.Ink,
                    content = if (n > 0) Palette.Ink else Palette.Paper,
                    outline = if (n > 0) Palette.PaperEdge else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_new_batch), style = MaterialTheme.typography.labelLarge)
                }

                if (!isPro) {
                    Spacer(Modifier.height(18.dp))
                    ProRow(onPro)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (!isPro) {
            AdBanner(Modifier.fillMaxWidth().navigationBarsPadding())
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

/**
 * The developed strip. Frames settle in one after another (30 ms apart, first eight only,
 * so a 100-photo batch does not keep the user waiting); each is a button that opens the copy.
 */
@Composable
private fun DevelopedStrip(saved: List<Uri>, settings: StampSettings, onOpen: (Uri) -> Unit) {
    val context = LocalContext.current
    // The cells are 3:4, so most photos are cropped. Crop toward the stamp's corner so the
    // date stays in view; on a paper border the date is in the foot, so keep the bottom.
    val focus = remember(settings) {
        val v = if (settings.frame.paper) 1f else settings.position.v.toFloat()
        BiasAlignment(settings.position.h.toFloat(), v)
    }
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp)) {
        itemsIndexed(saved, key = { _, uri -> uri.toString() }) { index, uri ->
            val appear = remember { Animatable(if (index < STAGGERED) 0f else 1f) }
            LaunchedEffect(Unit) {
                if (appear.value < 1f) {
                    kotlinx.coroutines.delay(index * 30L)
                    appear.animateTo(1f, tween(Motion.SCREEN, easing = Motion.EaseOut))
                }
            }
            val label = stringResource(R.string.cd_open_output, index + 1)
            FilmCell(
                frameNumber = index + 1,
                edgeNote = null,
                edgeNoteColor = Palette.EdgePrint,
                modifier = Modifier
                    .width(128.dp)
                    .graphicsLayer {
                        alpha = appear.value
                        translationY = (1f - appear.value) * 12.dp.toPx()
                    }
                    .clickable(onClickLabel = label, role = Role.Button) { onOpen(uri) },
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(uri).size(400).crossfade(Motion.SMALL).build(),
                    contentDescription = stringResource(R.string.cd_output, index + 1),
                    contentScale = ContentScale.Crop,
                    alignment = focus,
                    modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).background(Palette.FilmRaised),
                )
            }
        }
    }
}

private const val STAGGERED = 8

@Composable
private fun Note(text: String, problem: Boolean) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 8.dp)
                .size(width = 10.dp, height = 2.dp)
                .background(if (problem) Palette.Problem else Palette.InkLow),
        )
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (problem) Palette.Problem else Palette.InkMid)
    }
}

/** A quiet, single-line pointer to Pro. Not a banner, not a pop-up. */
@Composable
private fun ProRow(onPro: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onPro)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.done_pro_row),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.InkMid,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Palette.EdgePrint, modifier = Modifier.size(18.dp))
    }
}

private fun share(context: Context, uris: List<Uri>) {
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    }.apply {
        type = "image/jpeg"
        // ClipData carries the read grant to the receiving app for every photo.
        clipData = ClipData.newUri(context.contentResolver, "", uris.first()).also { clip ->
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_chooser)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.msg_no_share, Toast.LENGTH_SHORT).show()
    }
}

private fun openInGallery(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "image/jpeg")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.msg_no_gallery, Toast.LENGTH_SHORT).show()
    }
}
