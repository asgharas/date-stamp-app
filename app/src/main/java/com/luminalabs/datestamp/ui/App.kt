package com.luminalabs.datestamp.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.monetize.Ads
import com.luminalabs.datestamp.monetize.Entitlements
import com.luminalabs.datestamp.monetize.PlayBilling
import com.luminalabs.datestamp.monetize.Rewarded
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.components.CameraSnackbarHost
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.done.DoneScreen
import com.luminalabs.datestamp.ui.pick.PickScreen
import com.luminalabs.datestamp.ui.pick.PickViewModel
import com.luminalabs.datestamp.ui.pro.UnlockRequest
import com.luminalabs.datestamp.ui.pro.UnlockSheet
import com.luminalabs.datestamp.ui.progress.ProgressScreen
import com.luminalabs.datestamp.ui.style.StyleScreen
import com.luminalabs.datestamp.ui.style.StyleViewModel

/**
 * The four places in the app, in the order a batch moves through them. [order] keys the
 * screen transition, so a progress update re-renders the same screen instead of sliding
 * in a new one, and a screen that is leaving keeps the last state it showed.
 */
private sealed interface Screen {
    val order: Int

    data object Pick : Screen { override val order = 0 }
    data object Style : Screen { override val order = 1 }
    data class Progress(val state: StampJob.State.Running) : Screen { override val order = 2 }
    data class Done(val result: StampJob.State.Finished) : Screen { override val order = 3 }
}

/**
 * App shell. Four screens and no navigation library: a running or finished batch decides
 * the screen by itself (Progress, Done), so reopening the app from the notification lands
 * in the right place; otherwise the user moves between the photos and the editor.
 * Forward moves slide in from the right, back moves from the left (280 ms, ease-out).
 *
 * Pro parts can be tried freely. Stamp with a Pro part and no Pro opens the unlock sheet:
 * one video starts this one batch, Pro unlocks every batch, or switch to a free camera.
 * Nothing is remembered after the batch: the next one asks again.
 */
@Composable
fun DateStampApp(pickViewModel: PickViewModel, styleViewModel: StyleViewModel) {
    val context = LocalContext.current
    val activity = context as Activity
    val pick by pickViewModel.state.collectAsStateWithLifecycle()
    val job by StampJob.state.collectAsStateWithLifecycle()
    val isPro by Entitlements.isPro.collectAsStateWithLifecycle()
    val privacyRequired by Ads.privacyRequired.collectAsStateWithLifecycle()
    val price by PlayBilling.price.collectAsStateWithLifecycle()
    val busy by PlayBilling.busy.collectAsStateWithLifecycle()

    val video by Rewarded.state.collectAsStateWithLifecycle()

    var onStyle by rememberSaveable { mutableStateOf(false) }
    // The Pro-only sheet (menu, done screen).
    var showPro by rememberSaveable { mutableStateOf(false) }
    // A batch with Pro parts, held while the user picks how to unlock it.
    var unlock by remember { mutableStateOf<PendingUnlock?>(null) }
    // "Watch a video" was tapped before the video was ready: play it as soon as it is.
    var videoWanted by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val screen: Screen = when (val j = job) {
        is StampJob.State.Running -> Screen.Progress(j)
        is StampJob.State.Finished -> Screen.Done(j)
        StampJob.State.Idle -> if (onStyle && pick.photos.isNotEmpty()) Screen.Style else Screen.Pick
    }

    // Every screen is the light aluminium body: dark status and navigation bar icons.
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
    }

    // Banners wait for the first saved batch.
    LaunchedEffect(job) {
        val j = job
        if (j is StampJob.State.Finished && j.saved.isNotEmpty()) Ads.markSaved(context)
    }

    LaunchedEffect(Unit) {
        PlayBilling.events.collect { event ->
            val text = when (event) {
                PlayBilling.Event.THANKS -> R.string.msg_pro_thanks
                PlayBilling.Event.PENDING -> R.string.msg_pro_pending
                PlayBilling.Event.RESTORED -> R.string.msg_pro_restored
                PlayBilling.Event.NOTHING_TO_RESTORE -> R.string.msg_pro_none
                PlayBilling.Event.UNAVAILABLE -> R.string.pro_unavailable
            }
            if (event == PlayBilling.Event.THANKS || event == PlayBilling.Event.RESTORED) showPro = false
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(context.getString(text))
        }
    }

    // The progress notification needs permission on Android 13+. Ask once, before the batch
    // starts, so the system prompt never covers the progress screen. The batch starts
    // whatever the answer: without the notification it still runs and the screen shows it.
    var pending by remember { mutableStateOf<PendingBatch?>(null) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { StampJob.start(context, it.items, it.settings, skipped = it.skipped) }
        pending = null
    }
    val startBatch: (List<StampItem>, StampSettings) -> Unit = { items, settings ->
        val skipped = pick.photos.size - items.size
        if (shouldAskNotifications(context)) {
            markNotificationsAsked(context)
            pending = PendingBatch(items, settings, skipped)
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            StampJob.start(context, items, settings, skipped = skipped)
        }
    }

    // Pro bought (or restored) with a batch waiting: that batch starts at once.
    LaunchedEffect(isPro) {
        val p = unlock
        if (isPro && p != null) {
            unlock = null
            videoWanted = false
            startBatch(p.items, p.settings)
        }
    }

    // One watched video starts the waiting batch. A video closed early starts nothing.
    val watch: () -> Unit = watch@{
        val p = unlock ?: return@watch
        if (video != Rewarded.State.READY) {
            videoWanted = true
            if (video != Rewarded.State.LOADING) Rewarded.preload(context)
            return@watch
        }
        videoWanted = false
        val shown = Rewarded.show(activity) { earned ->
            // Get the next video ready for the next Pro batch.
            Rewarded.preload(context)
            if (earned) {
                startBatch(p.items, p.settings)
            } else {
                snackbar.currentSnackbarData?.dismiss()
                scope.launch { snackbar.showSnackbar(context.getString(R.string.unlock_video_early)) }
            }
        }
        // The sheet closes while the video plays; the batch starts when it ends.
        if (shown) unlock = null else videoWanted = true
    }
    LaunchedEffect(video, videoWanted) {
        when {
            !videoWanted -> Unit
            unlock == null -> videoWanted = false
            video == Rewarded.State.READY -> watch()
            video == Rewarded.State.FAILED -> videoWanted = false
        }
    }

    val menu = MenuActions(
        isPro = isPro,
        privacyRequired = privacyRequired,
        onPro = { showPro = true },
        onRestore = { PlayBilling.refresh(fromUser = true) },
        onPrivacy = { Ads.showPrivacyOptions(activity) },
    )

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = screen,
            contentKey = { it.order },
            transitionSpec = {
                val forward = targetState.order > initialState.order
                val spec = tween<IntOffset>(Motion.SCREEN, easing = Motion.EaseOut)
                (slideInHorizontally(spec) { w -> if (forward) w / 6 else -w / 6 } +
                    fadeIn(tween(Motion.SCREEN, easing = Motion.EaseOut))) togetherWith
                    (slideOutHorizontally(spec) { w -> if (forward) -w / 10 else w / 10 } +
                        fadeOut(tween(Motion.SMALL, easing = Motion.EaseOut)))
            },
            label = "screen",
        ) { target ->
            when (target) {
                Screen.Pick -> PickScreen(
                    viewModel = pickViewModel,
                    menu = menu,
                    onNext = { onStyle = true },
                )
                Screen.Style -> StyleScreen(
                    photos = pick.photos,
                    viewModel = styleViewModel,
                    isPro = isPro,
                    menu = menu,
                    onBack = { onStyle = false },
                    onStamp = { items, settings ->
                        if (settings.needsPro && !isPro) {
                            unlock = PendingUnlock(items, settings)
                            Rewarded.preload(context)
                        } else {
                            startBatch(items, settings)
                        }
                    },
                )
                is Screen.Progress -> ProgressScreen(state = target.state, onStop = { StampJob.stop(context) })
                is Screen.Done -> DoneScreen(
                    result = target.result,
                    isPro = isPro,
                    menu = menu,
                    onBack = {
                        StampJob.acknowledge()
                        onStyle = true
                    },
                    onNewBatch = {
                        StampJob.acknowledge()
                        onStyle = false
                        pickViewModel.clear()
                    },
                    onPro = { showPro = true },
                )
            }
        }

        // Above the dock, so a message never covers Stamp, Share or Stop.
        CameraSnackbarHost(
            state = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 100.dp),
        )
    }

    val waiting = unlock
    if (waiting != null || showPro) {
        UnlockSheet(
            request = waiting?.let { UnlockRequest(it.settings, it.items.size) },
            isPro = isPro,
            price = price,
            busy = busy,
            video = video,
            videoWanted = videoWanted,
            onWatch = watch,
            onBuy = { PlayBilling.buy(activity) },
            onRestore = { PlayBilling.refresh(fromUser = true) },
            onUseFree = {
                // Keep everything the user set; swap only the Pro parts for free ones, then
                // let them see the result in the preview before they stamp.
                styleViewModel.update { it.withoutPro() }
                unlock = null
                videoWanted = false
            },
            onDismiss = {
                unlock = null
                showPro = false
                videoWanted = false
            },
        )
    }
}

/**
 * Notifications are optional (progress outside the app, the "done" notice). Ask once, the
 * first time a batch starts, when there is a reason the user can see; never on launch.
 */
private fun shouldAskNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ASKED, false)

private fun markNotificationsAsked(context: Context) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ASKED, true).apply()
}

/** A batch held while the notification prompt is up. */
private class PendingBatch(val items: List<StampItem>, val settings: StampSettings, val skipped: Int)

/** A batch with Pro parts, held while the unlock sheet is up. */
private class PendingUnlock(val items: List<StampItem>, val settings: StampSettings)

private const val PREFS = "app"
private const val KEY_ASKED = "asked_notifications"
