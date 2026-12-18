package com.luminalabs.datestamp.ui.done

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.ui.components.AluButton
import com.luminalabs.datestamp.ui.components.AppMenu
import com.luminalabs.datestamp.ui.components.Bezel
import com.luminalabs.datestamp.ui.components.BodyTopBar
import com.luminalabs.datestamp.ui.components.Dock
import com.luminalabs.datestamp.ui.components.GlossButton
import com.luminalabs.datestamp.ui.components.HelpText
import com.luminalabs.datestamp.ui.components.KeyLabel
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.components.Osd
import com.luminalabs.datestamp.ui.components.RoundKey
import com.luminalabs.datestamp.ui.components.brushedAlu
import com.luminalabs.datestamp.ui.components.pressScale
import com.luminalabs.datestamp.ui.theme.Palette
import com.luminalabs.datestamp.ui.theme.UiFamily
import kotlinx.coroutines.launch

/**
 * The batch is saved. The copies play on the camera screen like a review mode: swipe or
 * use the arrow keys, tap a copy to open it in the gallery. Share sends all of them;
 * "Stamp a new batch" clears the photos; Back returns to the editor with the same photos,
 * to try another camera.
 *
 * No banner on this screen: Share and the gallery keys are the point of it.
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
    val saved = result.saved
    val n = saved.size

    Column(
        Modifier
            .fillMaxSize()
            .brushedAlu(),
    ) {
        BodyTopBar(
            title = if (n > 0) pluralStringResource(R.plurals.done_title, n, n) else stringResource(R.string.done_none_title),
            sub = when {
                result.stopped -> stringResource(R.string.done_stopped_kicker)
                n > 0 -> stringResource(R.string.done_saved_to)
                else -> null
            },
        ) { AppMenu(menu) }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            if (n > 0) {
                Review(saved, Modifier.weight(1f))
            } else {
                Bezel(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { Osd(stringResource(R.string.osd_no_image), Modifier.align(Alignment.Center)) }
            }
            if (result.failed > 0) {
                Spacer(Modifier.height(10.dp))
                HelpText(pluralStringResource(R.plurals.done_failed, result.failed, result.failed), warn = true)
            }
            if (result.skipped > 0) {
                Spacer(Modifier.height(if (result.failed > 0) 4.dp else 10.dp))
                HelpText(pluralStringResource(R.plurals.done_skipped, result.skipped, result.skipped))
            }
            if (!isPro) {
                Spacer(Modifier.height(6.dp))
                ProRow(onPro)
            } else {
                Spacer(Modifier.height(10.dp))
            }
        }

        Dock {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (n > 0) {
                    GlossButton(
                        title = stringResource(R.string.action_share),
                        onClick = { share(context, saved) },
                        modifier = Modifier.fillMaxWidth(),
                        trailing = { Icon(Icons.Rounded.Share, contentDescription = null, tint = Palette.Osd, modifier = Modifier.size(20.dp)) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (n > 0) {
                        AluButton(onClick = { openInGallery(context, saved.first()) }, modifier = Modifier.weight(1f)) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                KeyLabel(stringResource(R.string.action_open_gallery))
                            }
                        }
                    }
                    AluButton(onClick = onNewBatch, modifier = Modifier.weight(1f)) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            KeyLabel(stringResource(R.string.action_new_batch))
                        }
                    }
                }
            }
        }
    }
}

/** Review mode: one copy at a time on the camera screen, as it was saved. */
@Composable
private fun Review(saved: List<Uri>, modifier: Modifier) {
    val context = LocalContext.current
    val pager = rememberPagerState { saved.size }
    val scope = rememberCoroutineScope()
    Column(modifier) {
        Bezel(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            HorizontalPager(
                state = pager,
                key = { saved[it].toString() },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val uri = saved[page]
                val label = stringResource(R.string.cd_open_output, page + 1)
                AsyncImage(
                    model = remember(uri) { ImageRequest.Builder(context).data(uri).size(1200).crossfade(Motion.SMALL).build() },
                    contentDescription = stringResource(R.string.cd_output, page + 1),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClickLabel = label, role = Role.Button) { openInGallery(context, uri) }
                        .padding(vertical = 30.dp, horizontal = 8.dp),
                )
            }
            Osd(
                pluralStringResource(R.plurals.done_osd, saved.size, saved.size),
                Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = Palette.Led,
            )
            Osd(
                "%03d / %03d".format(pager.currentPage + 1, saved.size),
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                color = Palette.OsdMid,
            )
        }
        if (saved.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundKey(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.cd_prev_photo),
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    enabled = pager.currentPage > 0,
                    size = 40.dp,
                )
                Spacer(Modifier.weight(1f))
                RoundKey(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cd_next_photo),
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    enabled = pager.currentPage < saved.size - 1,
                    size = 40.dp,
                )
            }
        }
    }
}

/** A quiet, single-line pointer to Pro. Not a banner, not a pop-up. */
@Composable
private fun ProRow(onPro: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onPro)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.done_pro_row),
            fontFamily = UiFamily,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            color = Palette.EngraveMid,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Palette.Engrave, modifier = Modifier.size(18.dp))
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
