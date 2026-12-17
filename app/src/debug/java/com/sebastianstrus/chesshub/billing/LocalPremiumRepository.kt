package com.sebastianstrus.chesshub.billing

import android.app.Activity
import android.app.AlertDialog
import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/**
 * Pretends to be the store, so the paywall can be tried out before the products exist in the
 * Google Play Console. It sells the same products as the `Configuration.storekit` file of the iOS
 * app and is not part of release builds. Clearing the app's data gives the purchase back.
 */
class LocalPremiumRepository(private val saved: PersistedState<Boolean>) : PremiumRepository {

    override val isPremium: StateFlow<Boolean> get() = saved.state

    override val offers = MutableStateFlow<Offers>(Offers.Loading)

    override suspend fun loadOffers() {
        delay(400.milliseconds)
        offers.value = Offers.Available(
            listOf(
                PlanOffer(PremiumPlan.MONTHLY, "Monthly Premium", "$4.99", hasFreeWeek = true),
                PlanOffer(PremiumPlan.YEARLY, "Yearly Premium", "$29.99", hasFreeWeek = true),
                PlanOffer(PremiumPlan.LIFETIME, "Lifetime Access", "$49.99", hasFreeWeek = false),
            ),
        )
    }

    override suspend fun purchase(activity: Activity, plan: PremiumPlan): PurchaseResult {
        val isConfirmed = suspendCancellableCoroutine { continuation ->
            var answer = false
            AlertDialog.Builder(activity)
                .setTitle("Test purchase")
                .setMessage("${plan.productId}\n\nThis debug build uses a local catalogue. Nothing will be charged.")
                .setPositiveButton("Buy") { _, _ -> answer = true }
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener { continuation.resume(answer) }
                .show()
        }
        if (!isConfirmed) return PurchaseResult.Cancelled
        saved.update { true }
        return PurchaseResult.Purchased
    }

    override suspend fun refresh() = Unit
}
