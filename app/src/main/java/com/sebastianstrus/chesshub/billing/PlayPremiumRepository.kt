package com.sebastianstrus.chesshub.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/** Premium sold through Google Play. */
class PlayPremiumRepository(
    context: Context,
    private val saved: PersistedState<Boolean>,
    private val scope: CoroutineScope,
) : PremiumRepository {

    override val isPremium: StateFlow<Boolean> get() = saved.state

    private val currentOffers = MutableStateFlow<Offers>(Offers.Loading)
    override val offers: StateFlow<Offers> = currentOffers.asStateFlow()

    private var products: Map<PremiumPlan, ProductDetails> = emptyMap()

    /** The purchase the user is making right now. */
    private var purchase: CompletableDeferred<PurchaseResult>? = null

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases -> scope.launch { onPurchasesUpdated(result, purchases.orEmpty()) } }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private val connecting = Mutex()

    override suspend fun loadOffers() {
        if (currentOffers.value is Offers.Available) return
        currentOffers.value = Offers.Loading
        products = if (connect()) queryProducts() else emptyMap()
        val plans = PremiumPlan.entries.mapNotNull { plan -> products[plan]?.let { toOffer(plan, it) } }
        currentOffers.value = if (plans.isEmpty()) Offers.Unavailable else Offers.Available(plans)
    }

    override suspend fun purchase(activity: Activity, plan: PremiumPlan): PurchaseResult {
        val details = products[plan] ?: return PurchaseResult.Failed
        val product = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        if (plan.isSubscription) product.setOfferToken((bestOffer(details) ?: return PurchaseResult.Failed).offerToken)
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product.build())).build()

        val outcome = CompletableDeferred<PurchaseResult>()
        purchase = outcome
        val started = client.launchBillingFlow(activity, params)
        if (started.responseCode != BillingResponseCode.OK) onPurchasesUpdated(started, emptyList())
        return outcome.await()
    }

    override suspend fun refresh() {
        if (!connect()) return
        val owned = listOf(ProductType.SUBS, ProductType.INAPP).flatMap { type ->
            val result = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build())
            // Keep the last known state when the store cannot answer.
            if (result.billingResult.responseCode != BillingResponseCode.OK) return
            result.purchasesList
        }
        val premium = owned.filter { it.grantsPremium }
        saved.update { premium.isNotEmpty() }
        premium.forEach { acknowledge(it) }
    }

    private suspend fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>) {
        val outcome = when (result.responseCode) {
            BillingResponseCode.OK -> when {
                purchases.any { it.grantsPremium } -> PurchaseResult.Purchased
                purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> PurchaseResult.Pending
                else -> PurchaseResult.Cancelled
            }
            BillingResponseCode.USER_CANCELED -> PurchaseResult.Cancelled
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refresh()
                if (isPremium.value) PurchaseResult.Purchased else PurchaseResult.Failed
            }
            else -> {
                Log.w(TAG, "Purchase failed: ${result.responseCode} ${result.debugMessage}")
                PurchaseResult.Failed
            }
        }
        if (outcome == PurchaseResult.Purchased) saved.update { true }
        purchase?.complete(outcome)
        purchase = null
        purchases.filter { it.grantsPremium }.forEach { acknowledge(it) }
    }

    private val Purchase.grantsPremium: Boolean
        get() = purchaseState == Purchase.PurchaseState.PURCHASED && !isSuspended &&
            productsList.any { PremiumPlan.fromProductId(it.productId) != null }

    /** Google refunds purchases that are not acknowledged within three days. */
    private suspend fun acknowledge(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        val result = client.acknowledgePurchase(params)
        // Not a problem for the user: the next refresh tries again.
        if (result.responseCode != BillingResponseCode.OK) Log.w(TAG, "Not acknowledged: ${result.debugMessage}")
    }

    private suspend fun queryProducts(): Map<PremiumPlan, ProductDetails> =
        PremiumPlan.entries.groupBy { it.isSubscription }.flatMap { (isSubscription, plans) ->
            val type = if (isSubscription) ProductType.SUBS else ProductType.INAPP
            val products = plans.map {
                QueryProductDetailsParams.Product.newBuilder().setProductId(it.productId).setProductType(type).build()
            }
            client.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(products).build())
                .productDetailsList.orEmpty()
        }.mapNotNull { details -> PremiumPlan.fromProductId(details.productId)?.let { it to details } }.toMap()

    private fun toOffer(plan: PremiumPlan, details: ProductDetails): PlanOffer? {
        if (!plan.isSubscription) {
            val price = details.oneTimePurchaseOfferDetails?.formattedPrice ?: return null
            return PlanOffer(plan, details.name, price, hasFreeWeek = false)
        }
        val offer = bestOffer(details) ?: return null
        return PlanOffer(plan, details.name, offer.pricingPhases.pricingPhaseList.last().formattedPrice, offer.hasFreeWeek)
    }

    /** The offer with a free week when the user may have it, otherwise the plain subscription. */
    private fun bestOffer(details: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = details.subscriptionOfferDetails.orEmpty()
        return offers.firstOrNull { it.hasFreeWeek } ?: offers.firstOrNull { it.offerId == null } ?: offers.firstOrNull()
    }

    private val ProductDetails.SubscriptionOfferDetails.hasFreeWeek: Boolean
        get() = pricingPhases.pricingPhaseList.first().let { it.priceAmountMicros == 0L && it.billingPeriod in FREE_WEEK }

    private suspend fun connect(): Boolean = connecting.withLock {
        if (client.isReady) return true
        suspendCancellableCoroutine { continuation ->
            val answered = AtomicBoolean()
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (answered.compareAndSet(false, true)) continuation.resume(result.responseCode == BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (answered.compareAndSet(false, true)) continuation.resume(false)
                }
            })
        }
    }

    private companion object {
        const val TAG = "PlayPremiumRepository"
        val FREE_WEEK = setOf("P1W", "P7D")
    }
}
