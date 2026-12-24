package com.maxint.orca.core

import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.Purchase

/**
 * The purchase of [playProductId] ("<productId>:<basePlanId>" or "<productId>") that [customerId]
 * holds among this device's [purchases], or null.
 *
 * Play lists every subscription of the device's Google account. Purchases another Orca customer
 * made on it are left alone: replacing one would end that customer's plan.
 */
internal fun findReplacedPurchase(
    purchases: List<Purchase>,
    playProductId: String,
    customerId: String?,
): Purchase? {
    val productId = playProductId.substringBefore(":")
    if (productId.isEmpty() || customerId.isNullOrEmpty()) return null
    return purchases.firstOrNull {
        it.purchaseState == Purchase.PurchaseState.PURCHASED &&
            productId in it.products &&
            it.accountIdentifiers?.obfuscatedAccountId == customerId
    }
}

/**
 * Tells Play that the new subscription replaces [purchase]. Without it, two Play subscription
 * products stay active and both renew. The new plan starts at once and the time left on the old
 * one is credited to it (flutter_orca's default).
 */
internal fun replaceParams(purchase: Purchase): BillingFlowParams.SubscriptionUpdateParams =
    BillingFlowParams.SubscriptionUpdateParams.newBuilder()
        .setOldPurchaseToken(purchase.purchaseToken)
        .setSubscriptionReplacementMode(
            BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION
        )
        .build()
