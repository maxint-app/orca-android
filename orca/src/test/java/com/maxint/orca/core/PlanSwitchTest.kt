package com.maxint.orca.core

import com.android.billingclient.api.Purchase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Which purchase a plan change replaces. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlanSwitchTest {

    /** A purchase as Google Play reports it. */
    private fun purchase(
        productId: String,
        token: String,
        customer: String? = "cus_1",
        pending: Boolean = false,
    ) = Purchase(
        """{"orderId":"GPA.1","packageName":"com.example","productId":"$productId",
            "purchaseTime":1,"purchaseState":${if (pending) 4 else 0},"purchaseToken":"$token"
            ${customer?.let { ""","obfuscatedAccountId":"$it"""" }.orEmpty()}}""",
        "signature",
    )

    @Test
    fun `finds the current plan's purchase by its product and base plan id`() {
        val purchases = listOf(purchase("slot", "t_slot"), purchase("intelligence", "t_int"))
        assertEquals("t_int", findReplacedPurchase(purchases, "intelligence:monthly", "cus_1")?.purchaseToken)
        assertEquals("t_int", findReplacedPurchase(purchases, "intelligence", "cus_1")?.purchaseToken)
    }

    @Test
    fun `keeps other subscriptions, such as add-ons`() {
        assertNull(findReplacedPurchase(listOf(purchase("slot", "t_slot")), "intelligence:monthly", "cus_1"))
    }

    @Test
    fun `never replaces another customer's plan on the same Google account`() {
        val others = listOf(purchase("intelligence", "t_2", "cus_2"), purchase("intelligence", "t_3", null))
        assertNull(findReplacedPurchase(others, "intelligence:monthly", "cus_1"))
        assertNull(findReplacedPurchase(others, "intelligence:monthly", null))
        assertNull(findReplacedPurchase(others, "intelligence:monthly", ""))
    }

    @Test
    fun `a payment that is still pending can't be replaced`() {
        val pending = listOf(purchase("intelligence", "t_int", pending = true))
        assertNull(findReplacedPurchase(pending, "intelligence:monthly", "cus_1"))
    }

    @Test
    fun `a product id from another store matches nothing`() {
        assertNull(findReplacedPurchase(listOf(purchase("intelligence", "t_int")), "prod_123", "cus_1"))
        assertNull(findReplacedPurchase(listOf(purchase("intelligence", "t_int")), "", "cus_1"))
    }
}
