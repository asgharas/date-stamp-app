package com.luminalabs.datestamp.monetize

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Billing for the one product: Pro, a one-time purchase (no subscription).
 * Built defensively, like VibeCut's: no Play services, product not set up in the Play
 * Console yet, emulator without Play: the app stays free and shows the fallback price,
 * and never crashes.
 */
object PlayBilling : PurchasesUpdatedListener {

    /** In-app product id. Create it in Play Console > Monetize > In-app products. */
    const val PRO = "datestamp_pro"

    enum class Event { THANKS, PENDING, RESTORED, NOTHING_TO_RESTORE, UNAVAILABLE }

    private var client: BillingClient? = null
    private var details: ProductDetails? = null

    private val _price = MutableStateFlow<String?>(null)
    /** Local price from Google Play, or null until it loads. */
    val price: StateFlow<String?> = _price.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** One-off messages for the screen (snackbar). */
    val events: SharedFlow<Event> = _events.asSharedFlow()

    fun init(context: Context) {
        if (client != null) return
        runCatching {
            val c = BillingClient.newBuilder(context.applicationContext)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build()
            client = c
            c.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryProduct()
                        refresh(fromUser = false)
                    }
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }.onFailure { android.util.Log.w(TAG, "billing init failed", it) }
    }

    private fun queryProduct(then: (() -> Unit)? = null) {
        val c = client ?: return
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRO)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        c.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                details = queryResult.productDetailsList.firstOrNull { it.productId == PRO }
                _price.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
            }
            then?.invoke()
        }
    }

    /**
     * Reads what this Google account owns. On launch it runs quietly; from the menu's
     * "Restore purchase" it reports the result. Only an OK answer changes the cached
     * state, so an owner who is offline keeps Pro.
     */
    fun refresh(fromUser: Boolean) {
        // With auto reconnection on, a call on a dropped connection reconnects first.
        val c = client ?: run { if (fromUser) _events.tryEmit(Event.UNAVAILABLE); return }
        c.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        ) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                if (fromUser) _events.tryEmit(Event.UNAVAILABLE)
                return@queryPurchasesAsync
            }
            val owned = purchases.filter { PRO in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
            owned.forEach(::acknowledge)
            val had = Entitlements.isPro.value
            Entitlements.set(owned.isNotEmpty())
            if (fromUser) _events.tryEmit(if (owned.isNotEmpty()) Event.RESTORED else Event.NOTHING_TO_RESTORE)
            else if (!had && owned.isNotEmpty()) _events.tryEmit(Event.RESTORED)
        }
    }

    fun buy(activity: Activity) {
        val c = client ?: run { _events.tryEmit(Event.UNAVAILABLE); return }
        val d = details
        if (d == null) {
            // Not loaded yet (offline at launch, Play still connecting): fetch, then buy.
            _busy.value = true
            queryProduct {
                activity.runOnUiThread {
                    _busy.value = false
                    if (details != null) buy(activity) else _events.tryEmit(Event.UNAVAILABLE)
                }
            }
            return
        }
        _busy.value = true
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build()),
            )
            .build()
        val launched = runCatching { c.launchBillingFlow(activity, params) }.getOrNull()
        if (launched?.responseCode != BillingClient.BillingResponseCode.OK) {
            _busy.value = false
            if (launched?.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) refresh(fromUser = true)
            else _events.tryEmit(Event.UNAVAILABLE)
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        _busy.value = false
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty()
                .filter { PRO in it.products }
                .forEach { p ->
                    when (p.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            acknowledge(p)
                            Entitlements.set(true)
                            _events.tryEmit(Event.THANKS)
                        }
                        Purchase.PurchaseState.PENDING -> _events.tryEmit(Event.PENDING)
                        else -> Unit
                    }
                }
            // Bought on another phone, or before a reinstall.
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh(fromUser = true)
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> android.util.Log.w(TAG, "purchase failed: ${result.responseCode} ${result.debugMessage}")
        }
    }

    /** Play refunds purchases that are not acknowledged within 3 days. */
    private fun acknowledge(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        client?.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build(),
        ) { }
    }

    private const val TAG = "PlayBilling"
}
