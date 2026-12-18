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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.batch.StampItem
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.monetize.Ads
import com.luminalabs.datestamp.monetize.Entitlements
import com.luminalabs.datestamp.monetize.PlayBilling
import com.luminalabs.datestamp.stamp.StampSettings
import com.luminalabs.datestamp.ui.components.MenuActions
import com.luminalabs.datestamp.ui.components.Motion
import com.luminalabs.datestamp.ui.done.DoneScreen
import com.luminalabs.datestamp.ui.pick.PickScreen
import com.luminalabs.datestamp.ui.pick.PickViewModel
import com.luminalabs.datestamp.ui.pro.ProSheet
import com.luminalabs.datestamp.ui.progress.ProgressScreen
import com.luminalabs.datestamp.ui.style.StyleScreen
import com.luminalabs.datestamp.ui.style.StyleViewModel
import com.luminalabs.datestamp.ui.theme.Palette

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
 * in the right place; otherwise the user moves between the light table and the look screen.
 * Forward moves slide in from the right, back moves from the left (280 ms, ease-out).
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

    var onStyle by rememberSaveable { mutableStateOf(false) }
    var showPro by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    val screen: Screen = when (val j = job) {
        is StampJob.State.Running -> Screen.Progress(j)
        is StampJob.State.Finished -> Screen.Done(j)
        StampJob.State.Idle -> if (onStyle && pick.photos.isNotEmpty()) Screen.Style else Screen.Pick
    }
    val dark = screen is Screen.Progress

    // Dark status bar icons on paper, light ones in the darkroom.
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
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
                        if (settings.needsPro && !isPro) showPro = true else startBatch(items, settings)
                    },
                    onUnlock = { showPro = true },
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

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp),
        ) { data ->
            Snackbar(snackbarData = data, containerColor = Palette.Ink, contentColor = Palette.Paper)
        }
    }

    if (showPro) {
        ProSheet(
            isPro = isPro,
            price = price,
            busy = busy,
            onBuy = { PlayBilling.buy(activity) },
            onRestore = { PlayBilling.refresh(fromUser = true) },
            onDismiss = { showPro = false },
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

private const val PREFS = "app"
private const val KEY_ASKED = "asked_notifications"
