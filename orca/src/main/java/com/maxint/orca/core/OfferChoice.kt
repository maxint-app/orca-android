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

/** The days a first purchase of [basePlanId] is free with the offer [chooseOffer] takes, or null. */
internal fun trialDays(offers: List<ProductDetails.SubscriptionOfferDetails>, basePlanId: String): Int? {
    val first = chooseOffer(offers, basePlanId, withTrial = true)?.pricingPhases?.pricingPhaseList?.firstOrNull()
    if (first == null || first.priceAmountMicros != 0L) return null
    return periodDays(first.billingPeriod)?.let { it * first.billingCycleCount.coerceAtLeast(1) }
}

/** Play's ISO 8601 billing period (`P3D`, `P1W`, `P1M`) in days, a month being 30; null if unreadable. */
internal fun periodDays(period: String): Int? {
    val parts = Regex("""P(?:(\d+)Y)?(?:(\d+)M)?(?:(\d+)W)?(?:(\d+)D)?""").matchEntire(period) ?: return null
    val (years, months, weeks, days) = parts.destructured
    fun n(text: String) = text.toIntOrNull() ?: 0
    return (n(years) * 365 + n(months) * 30 + n(weeks) * 7 + n(days)).takeIf { it > 0 }
}
