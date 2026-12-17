package com.sebastianstrus.chesshub.ui.paywall

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.billing.Offers
import com.sebastianstrus.chesshub.billing.PremiumPlan
import com.sebastianstrus.chesshub.billing.PremiumRepository
import com.sebastianstrus.chesshub.billing.PurchaseResult
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the user has to know when a purchase did not go through. */
enum class PaywallMessage { PURCHASE_FAILED, STORE_UNAVAILABLE, PAYMENT_PENDING, NOTHING_TO_RESTORE }

class PaywallViewModel(private val premium: PremiumRepository) : ViewModel() {

    val isPremium: StateFlow<Boolean> = premium.isPremium
    val offers: StateFlow<Offers> = premium.offers

    var selectedPlan by mutableStateOf(PremiumPlan.YEARLY)

    /** True while the store is busy with the user's request. */
    var isBusy by mutableStateOf(false)
        private set

    var message by mutableStateOf<PaywallMessage?>(null)
        private set

    init {
        viewModelScope.launch { premium.loadOffers() }
    }

    fun buy(activity: Activity) = request {
        if (offers.value !is Offers.Available) premium.loadOffers()
        val plans = (offers.value as? Offers.Available)?.plans.orEmpty()
        if (plans.none { it.plan == selectedPlan }) return@request PaywallMessage.STORE_UNAVAILABLE
        when (premium.purchase(activity, selectedPlan)) {
            PurchaseResult.Purchased, PurchaseResult.Cancelled -> null
            PurchaseResult.Pending -> PaywallMessage.PAYMENT_PENDING
            PurchaseResult.Failed -> PaywallMessage.PURCHASE_FAILED
        }
    }

    fun restore() = request {
        premium.refresh()
        if (isPremium.value) null else PaywallMessage.NOTHING_TO_RESTORE
    }

    fun dismissMessage() {
        message = null
    }

    private fun request(action: suspend () -> PaywallMessage?) {
        if (isBusy) return
        isBusy = true
        viewModelScope.launch {
            try {
                message = action()
            } finally {
                isBusy = false
            }
        }
    }
}
