package com.sebastianstrus.chesshub.billing

import android.app.Activity
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

/** The ways to buy premium. The ids have to exist in the Google Play Console; the App Store uses the same ones. */
enum class PremiumPlan(val productId: String) {
    MONTHLY("com.chesshub.premium.monthly"),
    YEARLY("com.chesshub.premium.yearly"),
    LIFETIME("com.chesshub.premium.lifetime");

    val isSubscription: Boolean get() = this != LIFETIME

    companion object {
        fun fromProductId(id: String): PremiumPlan? = entries.firstOrNull { it.productId == id }
    }
}

/** A plan as the store sells it, in the user's language and currency. */
@Immutable
data class PlanOffer(
    val plan: PremiumPlan,
    val name: String,
    val price: String,
    /** The plan starts with seven free days. The store offers this only to new subscribers. */
    val hasFreeWeek: Boolean,
)

@Immutable
sealed interface Offers {
    data object Loading : Offers
    data object Unavailable : Offers
    data class Available(val plans: List<PlanOffer>) : Offers
}

sealed interface PurchaseResult {
    data object Purchased : PurchaseResult
    data object Cancelled : PurchaseResult

    /** Waiting for a payment that takes longer, for example in cash. Premium starts once it arrives. */
    data object Pending : PurchaseResult

    data object Failed : PurchaseResult
}

/** Knows whether the user has premium, and sells it. */
interface PremiumRepository {
    /** Starts with the last known value, so premium also works without a connection. */
    val isPremium: StateFlow<Boolean>

    val offers: StateFlow<Offers>

    /** Loads the prices, or tries again after a failure. */
    suspend fun loadOffers()

    suspend fun purchase(activity: Activity, plan: PremiumPlan): PurchaseResult

    /** Asks the store what the user owns. */
    suspend fun refresh()
}
