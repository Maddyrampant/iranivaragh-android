package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.network.dto.MoneyDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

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

    private val other = PublicEstimateRequest("other-SKU", 3)
    private val destination = DeliveryDestination(8, "pr-alborz", "ct-karaj")
    private val shippingLines = listOf(other, query).map { EstimateLineDto(it.variantId, it.quantity, null, emptyList()) }

    @Test fun `basket forwards exact SKU quantities and versioned destination without customer address`() {
        val request = basketEstimateInputOrNull(listOf(query, other), destination)
        assertEquals(
            PublicEstimateInputDto(
                PublicEstimateBasketDto(listOf(PublicEstimateLineInputDto("variant-1", 2), PublicEstimateLineInputDto("other-SKU", 3))),
                PublicEstimateDestinationDto(8, "pr-alborz", "ct-karaj"),
            ),
            request,
        )
        assertNull(basketEstimateInputOrNull(listOf(query, query), destination))
        assertNull(basketEstimateInputOrNull(emptyList(), destination))
        assertNull(basketEstimateInputOrNull(listOf(query.copy(quantity = 0)), destination))
        assertNull(basketEstimateInputOrNull(listOf(query), destination.copy(version = 0)))
        assertNull(basketEstimateInputOrNull(listOf(query), destination.copy(cityId = "not valid")))
    }

    @Test fun `maps free and progress only for the exact basket and selected destination`() {
        val requests = listOf(query, other)
        val free = PublicEstimateDataDto(shippingLines, EstimateShippingDto("FREE", "Courier"))
        assertEquals(BasketShippingEstimate.Free("Courier"), free.toBasketShippingOrNull(requests, destination))
        assertNull(free.toBasketShippingOrNull(requests, null))
        assertNull(free.toBasketShippingOrNull(listOf(query), destination))
        assertNull(free.copy(lines = listOf(shippingLines.first(), shippingLines.first())).toBasketShippingOrNull(requests, destination))
        assertNull(free.toBasketShippingOrNull(listOf(query.copy(quantity = 5), other), destination))
        val progress = free.copy(shipping = EstimateShippingDto("PROGRESS", "Courier", MoneyDto("100000"), 2, 55))
        assertEquals(
            BasketShippingEstimate.Progress("Courier", Money(100000.toBigInteger()), 2, 55),
            progress.toBasketShippingOrNull(requests, destination),
        )
    }

    @Test fun `never treats unavailable absent or malformed estimates as free shipping`() {
        val requests = listOf(query, other)
        fun response(value: EstimateShippingDto?, place: DeliveryDestination? = destination) =
            PublicEstimateDataDto(shippingLines, value).toBasketShippingOrNull(requests, place)
        assertEquals(BasketShippingEstimate.NotOffered, response(null))
        assertEquals(BasketShippingEstimate.NotOffered, response(EstimateShippingDto("UNAVAILABLE")))
        assertEquals(BasketShippingEstimate.ChooseDestination, response(EstimateShippingDto("CHOOSE_DESTINATION"), null))
        assertNull(response(EstimateShippingDto("CHOOSE_DESTINATION")))
        assertNull(response(EstimateShippingDto("FREE", " ")))
        assertNull(response(EstimateShippingDto("UNKNOWN")))
        assertNull(response(EstimateShippingDto("PROGRESS", "Courier", MoneyDto("0"), 0, 98)))
        assertNull(response(EstimateShippingDto("PROGRESS", "Courier", MoneyDto("500", "USD"), 2, 50)))
        assertNull(response(EstimateShippingDto("PROGRESS", "Courier", MoneyDto("500"), 2, 100)))
    }

    @Test fun `posts the public versioned basket without personal address or authentication`() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            server.enqueue(
                MockResponse.Builder().code(200).body(
                    """{"data":{"shipping":{"state":"FREE","methodTitle":"Courier"},"lines":[{"variantId":"other-SKU","quantity":3,"current":null,"tiers":[]},{"variantId":"variant-1","quantity":2,"current":null,"tiers":[]}]}}""",
                ).build(),
            )
            val api = Retrofit.Builder()
                .baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(PublicCommerceEstimateApi::class.java)
            val quote = PublicCommerceEstimateRepositoryImpl(api, json).estimateShipping(listOf(query, other), destination)
            assertEquals(BasketShippingEstimate.Free("Courier"), (quote as? AppResult.Success)?.data)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/v1/commerce/estimate", request.target)
            assertEquals("no-store", request.headers["Cache-Control"])
            assertNull(request.headers["Authorization"])
            assertEquals(
                json.parseToJsonElement("""{"basket":{"lines":[{"variantId":"variant-1","quantity":2},{"variantId":"other-SKU","quantity":3}]},"destination":{"version":8,"provinceId":"pr-alborz","cityId":"ct-karaj"}}"""),
                json.parseToJsonElement(request.body?.utf8().orEmpty()),
            )
        }
    }

    private fun payload(line: EstimateLineDto) = PublicEstimateDataDto(listOf(line), EstimateShippingDto("CHOOSE_DESTINATION"))
}
