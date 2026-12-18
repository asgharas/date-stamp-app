package com.luminalabs.datestamp.monetize

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
import com.luminalabs.datestamp.ui.theme.LabelMono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Two ad spots, both where the user is waiting or done, never in the way of the work:
 *  1. a medium rectangle on the stamping screen, while the batch runs;
 *  2. an adaptive banner at the foot of the done screen.
 * No interstitials, no ads on the photo grid or the look picker, none for Pro users.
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
}

/** Adaptive banner for the done screen. Takes no space for Pro users or before consent. */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    AdSlot(modifier, unit = BuildConfig.ADMOB_BANNER_UNIT, labelColor = null) { ctx ->
        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp)
    }
}

/**
 * 300 x 250 rectangle for the stamping screen, with a small "AD" label above it so it is
 * never mistaken for the app's own content. The space is held from the start, so nothing
 * on screen jumps when the ad arrives.
 */
@Composable
fun AdRect(modifier: Modifier = Modifier, labelColor: Color) {
    AdSlot(modifier, unit = BuildConfig.ADMOB_RECT_UNIT, labelColor = labelColor) { AdSize.MEDIUM_RECTANGLE }
}

@Composable
private fun AdSlot(
    modifier: Modifier,
    unit: String,
    labelColor: Color?,
    size: (Context) -> AdSize,
) {
    val pro by Entitlements.isPro.collectAsState()
    val ready by Ads.ready.collectAsState()
    if (pro || !ready) return
    var loaded by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<AdView?>(null) }
    DisposableEffect(Unit) { onDispose { view?.destroy() } }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (labelColor != null && loaded) {
            Text(stringResource(R.string.ad_label), style = LabelMono.copy(fontSize = 9.sp), color = labelColor)
        }
        AndroidView(
            modifier = if (labelColor != null) Modifier.size(300.dp, 250.dp) else Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(size(ctx))
                    adUnitId = unit
                    adListener = object : AdListener() {
                        override fun onAdLoaded() { loaded = true }
                        override fun onAdFailedToLoad(error: LoadAdError) { loaded = false }
                    }
                    runCatching { loadAd(AdRequest.Builder().build()) }
                    view = this
                }
            },
        )
    }
}
