package com.maxint.orca.core

import com.android.billingclient.api.ProductDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Which of Google Play's offers a purchase uses. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfferChoiceTest {

    private fun phase(micros: Long, period: String, recurrence: Int) =
        """{"priceAmountMicros":$micros,"priceCurrencyCode":"USD","formattedPrice":"${micros / 1_000_000}",
            "billingPeriod":"$period","recurrenceMode":$recurrence}"""

    private fun offer(basePlan: String, token: String, id: String? = null, first: String? = null) =
        """{"offerIdToken":"$token","basePlanId":"$basePlan",${id?.let { """"offerId":"$it",""" }.orEmpty()}
            "pricingPhases":[${listOfNotNull(first, phase(15_000_000, "P1M", 1)).joinToString()}],"offerTags":[]}"""

    /** The offers as the billing library parses them from Play's answer. */
    private fun offers(vararg json: String): List<ProductDetails.SubscriptionOfferDetails> {
        val details = """{"productId":"intelligence","type":"subs","title":"t","name":"n","description":"d",
            "subscriptionOfferDetails":[${json.joinToString()}]}"""
        val parse = ProductDetails::class.java.getDeclaredConstructor(String::class.java)
        parse.isAccessible = true
        return parse.newInstance(details).subscriptionOfferDetails!!
    }

    private val trial = offer("monthly", "t_trial", "free-week", phase(0, "P1W", 3))
    private val discount = offer("monthly", "t_discount", "half-off", phase(7_500_000, "P1M", 3))
    private val plain = offer("monthly", "t_plain")
    private val yearlyTrial = offer("yearly", "t_yearly_trial", "free-week", phase(0, "P1W", 3))

    private fun chosen(basePlan: String, withTrial: Boolean, vararg json: String) =
        chooseOffer(offers(*json), basePlan, withTrial)?.offerToken

    @Test
    fun `a first purchase takes the free trial, wherever Play lists it`() {
        assertEquals("t_trial", chosen("monthly", true, trial, plain))
        assertEquals("t_trial", chosen("monthly", true, plain, discount, trial))
    }

    @Test
    fun `a plan change buys the plan itself`() {
        assertEquals("t_plain", chosen("monthly", false, trial, plain))
    }

    @Test
    fun `without a trial left, a first purchase buys the plan itself`() {
        assertEquals("t_plain", chosen("monthly", true, plain))
        assertEquals("t_plain", chosen("monthly", true, discount, plain))
    }

    @Test
    fun `never takes another base plan's trial`() {
        assertEquals("t_plain", chosen("monthly", true, yearlyTrial, plain))
        assertEquals("t_plain", chosen("", true, yearlyTrial, plain))
        assertNull(chosen("weekly", true, yearlyTrial, plain))
    }

    @Test
    fun `reports how long the trial is, only when Play offers one`() {
        assertEquals(7, trialDays(offers(plain, trial), "monthly"))
        assertEquals(3, trialDays(offers(offer("weekly", "t", "free", phase(0, "P3D", 3)), offer("weekly", "p")), "weekly"))
        assertNull(trialDays(offers(plain), "monthly"))
        assertNull(trialDays(offers(plain, discount), "monthly"))
        assertNull(trialDays(offers(plain, yearlyTrial), "monthly"))
    }

    @Test
    fun `reads Play's billing periods`() {
        assertEquals(listOf(3, 7, 14, 30, 365), listOf("P3D", "P1W", "P2W", "P1M", "P1Y").map { periodDays(it) })
        assertNull(periodDays(""))
        assertNull(periodDays("P"))
    }
}
