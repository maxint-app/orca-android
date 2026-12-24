package com.maxint.orca.core

import com.maxint.orca.generated.infrastructure.Serializer
import com.maxint.orca.generated.models.TenantEntitlement
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A purchase nobody is identified for would be paid and reach no customer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PurchaseIdentityTest {

    private fun product(id: String) =
        """{"description":null,"id":"$id","metadata":null,"name":"Pro","product_id":"pro:monthly"}"""

    private val pro = Serializer.moshi.adapter(TenantEntitlement::class.java).fromJson(
        """{"description":"","entitlement_type":"subscription","id":"ent-1","metadata":null,"name":"Pro",
            "period_ms":2592000000,"products":{"appstore":${product("a")},"gocardless":${product("g")},
            "playstore":${product("p")},"stripe":${product("s")}}}"""
    )!!

    @Test
    fun `refuses to buy or change a plan before identify`() {
        Orca.configure(
            RuntimeEnvironment.getApplication(),
            // Nothing listens there: the check must come before any request.
            OrcaConfiguration("pk", OrcaEnvironment.SANDBOX, "http://127.0.0.1:9", customerEmail = null),
        )
        for (replacing in listOf(null, "basic:monthly")) {
            val error = assertThrows(IllegalStateException::class.java) {
                runBlocking { Orca.purchase(pro, replacing) }
            }
            assertTrue(error.message, error.message!!.contains("not identified"))
        }
    }
}
