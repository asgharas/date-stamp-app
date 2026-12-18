package com.luminalabs.datestamp.monetize

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.luminalabs.datestamp.BuildConfig
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.ui.theme.EngravedLabel
import com.luminalabs.datestamp.ui.theme.Palette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The ad rules (his, Dec 2026): not greedy, and never in front of an important button.
 *
 *  - Two banners and one rewarded video, nothing else. No interstitials, no app-open ads.
 *  - Banner 1 sits on the photo list, under the top bar and above the photos.
 *  - Banner 2 sits at the very end of the editor's scrolling panel, far from the Stamp
 *    button, after a rule and a wide gap.
 *  - No banner on the saving screen, the done screen or the unlock sheet.
 *  - No banner until the user's first saved batch: the first run is ad free.
 *  - The rewarded video is only ever started by the user ("Watch a video" on a Pro part),
 *    so it is allowed before the first save. One video unlocks one batch, no timer.
 *  - Pro removes every ad, banners included.
 *
 * Consent (Google's UMP): no ad is requested until consent is settled. Users in the EEA,
 * UK and similar regions see Google's consent form first; everyone else starts at once.
 */
object Ads {

    @Volatile private var initialized = false
    private val _ready = MutableStateFlow(false)
    /** True once consent allows ads and the SDK is started. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyRequired = MutableStateFlow(false)
    /** The menu must offer "Privacy choices" (where the consent form applies). */
    val privacyRequired: StateFlow<Boolean> = _privacyRequired.asStateFlow()

    private val _hasSavedOnce = MutableStateFlow(false)
    /** The user has saved at least one stamped photo. Banners wait for this. */
    val hasSavedOnce: StateFlow<Boolean> = _hasSavedOnce.asStateFlow()

    /** Reads what is on record from earlier launches. Call before any screen shows. */
    fun init(context: Context) {
        _hasSavedOnce.value = prefs(context).getBoolean(KEY_SAVED_ONCE, false)
    }

    /** Called when a batch finishes with at least one photo saved. */
    fun markSaved(context: Context) {
        if (_hasSavedOnce.value) return
        _hasSavedOnce.value = true
        prefs(context).edit().putBoolean(KEY_SAVED_ONCE, true).apply()
    }

    /** Call from the activity on every launch; cheap after the first time. */
    fun gatherConsentAndInit(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    updatePrivacy(info)
                    if (info.canRequestAds()) start(activity.applicationContext)
                }
            },
            {
                // Offline or form failed: use consent already on record, if any.
                if (info.canRequestAds()) start(activity.applicationContext)
            },
        )
        // Consent from an earlier launch: start now, not after the network call.
        updatePrivacy(info)
        if (info.canRequestAds()) start(activity.applicationContext)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            updatePrivacy(UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    private fun updatePrivacy(info: ConsentInformation) {
        _privacyRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun start(context: Context) {
        if (initialized) return
        initialized = true
        // The store listing is rated Everyone, so ads must be too.
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                .build(),
        )
        runCatching { MobileAds.initialize(context) {} }
            .onFailure { android.util.Log.w("Ads", "init failed", it) }
        _ready.value = true
    }

    private fun prefs(context: Context) = context.getSharedPreferences("ads", Context.MODE_PRIVATE)

    private const val KEY_SAVED_ONCE = "saved_once"
}

/** The two banner spots. Each has its own unit so AdMob reports them apart. */
enum class BannerSpot(val unit: String) {
    PHOTOS(BuildConfig.ADMOB_BANNER_UNIT),
    EDITOR(BuildConfig.ADMOB_EDITOR_BANNER_UNIT),
}

/**
 * Adaptive banner with a small engraved "AD" label above it, so it is never mistaken for
 * the app's own controls. Takes no space for Pro users, before consent, or before the
 * first saved batch. Once shown, its height is held from the start, so nothing on screen
 * jumps when the ad arrives; it folds away only if no ad can be had.
 */
@Composable
fun AdBanner(spot: BannerSpot, modifier: Modifier = Modifier) {
    val pro by Entitlements.isPro.collectAsState()
    val ready by Ads.ready.collectAsState()
    val savedOnce by Ads.hasSavedOnce.collectAsState()
    if (pro || !ready || !savedOnce) return
    var failed by remember { mutableStateOf(false) }
    if (failed) return

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val context = LocalContext.current
        val widthDp = maxWidth.value.toInt()
        val size = remember(widthDp) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp) }
        var view by remember { mutableStateOf<AdView?>(null) }

        // Banners pause with the screen, as Google asks.
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(lifecycle) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> view?.pause()
                    Lifecycle.Event.ON_RESUME -> view?.resume()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }

        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.ad_label),
                style = EngravedLabel.copy(fontSize = 8.sp, lineHeight = 10.sp),
                color = Palette.EngraveLow,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(size.height.dp),
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(size)
                        adUnitId = spot.unit
                        adListener = object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                failed = true
                            }
                        }
                        runCatching { loadAd(AdRequest.Builder().build()) }
                        view = this
                    }
                },
                onRelease = { it.destroy() },
            )
        }
    }
}
