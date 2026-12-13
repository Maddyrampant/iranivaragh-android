package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.network.dto.MoneyDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicCommerceEstimateTest {
    private val query = PublicEstimateRequest("variant-1", 2)
    private val price = EstimatePointDto(2, MoneyDto("100"), MoneyDto("50"), MoneyDto("10"), false)

    @Test fun `uses server quote and indicates that destination has not been selected`() {
        val result = payload(EstimateLineDto(query.variantId, query.quantity, price, listOf(price))).toDomainOrNull(query)
        assertEquals("100", result?.current?.lineTotal?.amount.toString())
        assertEquals("10", result?.current?.tierSaving?.amount.toString())
        assertTrue(result?.needsDestination == true)
    }

    @Test fun `rejects a stale SKU quantity and private trade data in the public response`() {
        assertNull(payload(EstimateLineDto("different", 2, price, emptyList())).toDomainOrNull(query))
        assertNull(payload(EstimateLineDto(query.variantId, 1, price, emptyList())).toDomainOrNull(query))
        assertNull(payload(EstimateLineDto(query.variantId, 2, price.copy(trade = true), emptyList())).toDomainOrNull(query))
    }

    private fun payload(line: EstimateLineDto) = PublicEstimateDataDto(listOf(line), EstimateShippingDto("CHOOSE_DESTINATION"))
}
