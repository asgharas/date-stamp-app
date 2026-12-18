package com.luminalabs.datestamp.monetize

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What the user owns: free, or Pro (one-time purchase). Cached on the phone so Pro works
 * offline; [PlayBilling] corrects it from Google Play on every launch (a refund turns it off).
 */
object Entitlements {

    /** Shown until Google Play returns the real, local price. */
    const val PRO_FALLBACK_PRICE = "$1.99"

    private var prefs: SharedPreferences? = null
    private val _isPro = MutableStateFlow(false)
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    fun init(context: Context) {
        val p = context.getSharedPreferences("entitlements", Context.MODE_PRIVATE)
        prefs = p
        _isPro.value = p.getBoolean(KEY_PRO, false)
    }

    internal fun set(pro: Boolean) {
        _isPro.value = pro
        prefs?.edit()?.putBoolean(KEY_PRO, pro)?.apply()
    }

    private const val KEY_PRO = "pro"
}
