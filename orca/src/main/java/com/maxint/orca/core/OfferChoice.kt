package com.maxint.orca.core

import com.android.billingclient.api.ProductDetails

/**
 * The offer to buy a subscription with, among the [offers] Play returned for it.
 *
 * Play lists the base plan itself (no offer id) next to its offers, and returns a free trial only
 * to someone who can still have it. Buying the base plan charges at once even when a trial exists,
 * so a first purchase ([withTrial]) takes the trial. A plan change doesn't: it is prorated.
 *
 * [basePlanId] is empty when the product id doesn't name one.
 */
internal fun chooseOffer(
    offers: List<ProductDetails.SubscriptionOfferDetails>,
    basePlanId: String,
    withTrial: Boolean,
): ProductDetails.SubscriptionOfferDetails? {
    val candidates = if (basePlanId.isEmpty()) offers else offers.filter { it.basePlanId == basePlanId }
    val plain = candidates.firstOrNull { it.offerId == null }
    val trial = if (!withTrial) null else candidates.firstOrNull { offer ->
        (plain == null || offer.basePlanId == plain.basePlanId) &&
            offer.offerId != null &&
            offer.pricingPhases.pricingPhaseList.firstOrNull()?.priceAmountMicros == 0L
    }
    return trial ?: plain ?: candidates.firstOrNull()
}
