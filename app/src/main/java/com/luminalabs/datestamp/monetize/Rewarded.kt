package com.luminalabs.datestamp.monetize

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.luminalabs.datestamp.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one rewarded video: one watched video stamps one batch with Pro parts. No timer, no
 * 24-hour unlock, nothing stored. The video is loaded ahead of time (when the editor shows
 * a Pro part) so "Watch a video" starts at once instead of making the user wait.
 */
object Rewarded {

    enum class State { IDLE, LOADING, READY, FAILED }

    private val _state = MutableStateFlow(State.IDLE)
    val state: StateFlow<State> = _state.asStateFlow()

    private var ad: RewardedAd? = null
    private var loadedAt = 0L

    /**
     * Loads a video if none is ready. Does nothing for Pro users. Before the ads SDK is
     * ready (consent not finished, or no network at start) there is no video to load, so
     * the state reads FAILED: the unlock sheet then says so instead of waiting for ever.
     */
    fun preload(context: Context) {
        if (Entitlements.isPro.value) return
        if (!Ads.ready.value) {
            if (_state.value != State.READY) _state.value = State.FAILED
            return
        }
        if (_state.value == State.LOADING) return
        if (ad != null && SystemClock.elapsedRealtime() - loadedAt < MAX_AGE_MS) return
        ad = null
        _state.value = State.LOADING
        RewardedAd.load(
            context.applicationContext,
            BuildConfig.ADMOB_REWARDED_UNIT,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedAd) {
                    ad = loaded
                    loadedAt = SystemClock.elapsedRealtime()
                    _state.value = State.READY
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    ad = null
                    _state.value = State.FAILED
                }
            },
        )
    }

    /**
     * Plays the loaded video. [onClosed] runs once, after the video is gone, with true only
     * if the user watched to the reward. Returns false (and loads a new one) when no fresh
     * video is ready.
     */
    fun show(activity: Activity, onClosed: (earned: Boolean) -> Unit): Boolean {
        val current = ad
        if (current == null || SystemClock.elapsedRealtime() - loadedAt >= MAX_AGE_MS) {
            ad = null
            _state.value = State.IDLE
            preload(activity)
            return false
        }
        ad = null
        _state.value = State.IDLE
        var earned = false
        var closed = false
        fun close() {
            if (closed) return
            closed = true
            onClosed(earned)
        }
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = close()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = close()
        }
        current.show(activity, OnUserEarnedRewardListener { earned = true })
        return true
    }

    /** Google: a loaded rewarded ad expires after one hour. Load a new one before that. */
    private const val MAX_AGE_MS = 55L * 60 * 1000
}
