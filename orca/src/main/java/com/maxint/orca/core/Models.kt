package com.maxint.orca.core

import com.maxint.orca.generated.models.TenantEntitlement
import com.squareup.moshi.Json

enum class OrcaEnvironment {
    @Json(name = "sandbox")
    SANDBOX,

    @Json(name = "prod")
    PRODUCTION
}

data class OrcaConfiguration(
    val publicKey: String,
    val environment: OrcaEnvironment,
    val baseUrl: String = "https://api.orca.maxint.com",
    val customerEmail: String?

)

/** How a Play billing flow ended. */
enum class PurchaseEventType {
    /** Google Play charged the user and Orca's server recorded the purchase. */
    SUCCESS,

    /** The user closed the billing flow without buying. */
    CANCELED,

    /** Google Play charged the user, but Orca's server could not record the purchase. */
    FAILED,

    /** The billing flow failed in Google Play (network, billing unavailable, ...). */
    ERROR,
}

/**
 * The outcome of a billing flow started with [Orca.purchase].
 *
 * @property productIds the Play product ids of the purchase (empty for [PurchaseEventType.CANCELED]
 *   and [PurchaseEventType.ERROR]).
 * @property message Play's debug message or the server error, when there is one.
 */
data class PurchaseEvent(
    val type: PurchaseEventType,
    val productIds: List<String> = emptyList(),
    val message: String? = null,
)

/** Receives [PurchaseEvent]s; set it with [Orca.setPurchaseListener]. May be called on any thread. */
fun interface PurchaseListener {
    fun onPurchaseEvent(event: PurchaseEvent)
}

sealed interface StoreProduct {
    val id: String
    val name: String
    val currencyCode: String
    val description: String
    val entitlement: TenantEntitlement
    val price: Float
    val formattedPrice: String

    data class Subscription(
        override val id: String,
        override val name: String,
        override val currencyCode: String,
        override val description: String,
        override val entitlement: TenantEntitlement,
        override val price: Float,
        override val formattedPrice: String,
        val subscriptionPeriodDays: Int?,
        /** How long a first purchase is free, when Play offers this customer a trial; else null. */
        val trialDays: Int? = null,
    ) : StoreProduct

    data class Consumable(
        override val id: String,
        override val name: String,
        override val currencyCode: String,
        override val description: String,
        override val entitlement: TenantEntitlement,
        override val price: Float,
        override val formattedPrice: String,
    ) : StoreProduct

    data class NonConsumable(
        override val id: String,
        override val name: String,
        override val currencyCode: String,
        override val description: String,
        override val entitlement: TenantEntitlement,
        override val price: Float,
        override val formattedPrice: String,
    ) : StoreProduct
}