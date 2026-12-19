package com.maxint.orca

import com.maxint.orca.generated.infrastructure.Serializer
import com.maxint.orca.generated.models.TenantListEntitlementsResponseBody
import com.maxint.orca.generated.models.TenantListProductsResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Orca stores `metadata` in a nullable jsonb column and sends `null` when
 * it is unset, even though the OpenAPI spec lists it as a required string.
 */
class TenantModelsDecodingTest {

    private fun product(id: String, metadata: String) = """
        {
            "description": null,
            "id": "$id",
            "metadata": $metadata,
            "name": "Premium",
            "product_id": "premium:monthly"
        }
    """

    private fun entitlementsJson(metadata: String) = """
        {
            "data": [
                {
                    "description": "Premium subscription",
                    "entitlement_type": "subscription",
                    "id": "ent-1",
                    "metadata": $metadata,
                    "name": "Premium",
                    "period_ms": 2592000000,
                    "products": {
                        "appstore": ${product("as-1", metadata)},
                        "gocardless": ${product("gc-1", metadata)},
                        "playstore": ${product("ps-1", metadata)},
                        "stripe": ${product("st-1", metadata)}
                    }
                }
            ]
        }
    """

    private val entitlementsAdapter =
        Serializer.moshi.adapter(TenantListEntitlementsResponseBody::class.java)

    @Test
    fun entitlementsDecodeWithNullMetadata() {
        val body = entitlementsAdapter.fromJson(entitlementsJson("null"))!!
        val entitlement = body.data!!.single()
        assertNull(entitlement.metadata)
        assertNull(entitlement.products.playstore.metadata)
        assertEquals("premium:monthly", entitlement.products.playstore.productId)
    }

    @Test
    fun entitlementsDecodeWithMetadata() {
        // Go sends the jsonb bytes base64-encoded: "{}" -> "e30=".
        val body = entitlementsAdapter.fromJson(entitlementsJson("\"e30=\""))!!
        val entitlement = body.data!!.single()
        assertEquals("e30=", entitlement.metadata)
        assertEquals("e30=", entitlement.products.playstore.metadata)
    }

    @Test
    fun entitlementsDecodeWithMissingMetadata() {
        val json = entitlementsJson("null").replace("\"metadata\": null,", "")
        val entitlement = entitlementsAdapter.fromJson(json)!!.data!!.single()
        assertNull(entitlement.metadata)
        assertNull(entitlement.products.stripe.metadata)
    }

    @Test
    fun productsDecodeWithNullMetadata() {
        val json = """
            {
                "data": [
                    {
                        "description": null,
                        "entitlement_id": "ent-1",
                        "id": "ps-1",
                        "metadata": null,
                        "name": "Premium",
                        "product_id": "premium:monthly",
                        "store": "playstore"
                    }
                ]
            }
        """
        val body = Serializer.moshi.adapter(TenantListProductsResponseBody::class.java)
            .fromJson(json)!!
        assertNull(body.data!!.single().metadata)
    }
}
