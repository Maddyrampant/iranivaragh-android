package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.fakePrincipal
import java.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CustomerCartShippingTest {
    private val sessions = FakeSessionManager()
    private val json = Json { ignoreUnknownKeys = true }
    private val destination = DeliveryDestination(2, "tehran", "tehran-city")
    private val lines = listOf(PublicEstimateRequest("sku-1", 2))

    @Test
    fun signedCartUsesServerBasketAndMapsConfirmedShipping() = runTest {
        MockWebServer().use { server ->
            server.start()
            val owner = establish()
            val repo = repository(server)
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"lines":[{"variantId":"sku-1","quantity":2,"current":null,"tiers":[]}],"shipping":{"state":"FREE","methodTitle":"ارسال"}}}""",
            ).build())
            val result = repo.estimateShipping(owner, lines, destination)
            assertEquals(BasketShippingEstimate.Free("ارسال"), (result as AppResult.Success).data)
            val call = server.takeRequest()
            assertEquals("POST", call.method)
            assertEquals("/api/v1/commerce/estimate/customer", call.target)
            assertEquals("no-store", call.headers["Cache-Control"])
            assertEquals(json.parseToJsonElement(
                """{"basket":{"cart":true},"destination":{"version":2,"provinceId":"tehran","cityId":"tehran-city"}}""",
            ), json.parseToJsonElement(call.body!!.utf8()))
        }
    }

    @Test
    fun signedOutOrStaleCartCannotUseThePrivateEstimate() = runTest {
        MockWebServer().use { server ->
            server.start()
            val repo = repository(server)
            val signedOut = repo.estimateShipping(SessionIdentity("fixture", "signed-out"), lines, destination)
            assertEquals("AUTH_SESSION_INVALID", (signedOut as AppResult.Failure).error.code)
            assertEquals(0, server.requestCount)
            val owner = establish()
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"lines":[{"variantId":"sku-1","quantity":9,"current":null,"tiers":[]}],"shipping":{"state":"FREE","methodTitle":"ارسال"}}}""",
            ).build())
            assertTrue(repo.estimateShipping(owner, lines, destination) is AppResult.Failure)
            assertEquals(1, server.requestCount)
        }
    }

    private fun establish(): SessionIdentity {
        sessions.establish(NativeSession(
            AccessToken("fixture-access-token"), RefreshToken("fixture-refresh-token"),
            Instant.parse("2026-12-15T00:00:00Z"), fakePrincipal(),
        ))
        return sessions.sessionState.value!!
    }

    private fun repository(server: MockWebServer): CustomerCartShippingRepositoryImpl {
        val retrofit = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
        return CustomerCartShippingRepositoryImpl(retrofit.create(CustomerCartShippingApi::class.java), sessions, json)
    }
}
