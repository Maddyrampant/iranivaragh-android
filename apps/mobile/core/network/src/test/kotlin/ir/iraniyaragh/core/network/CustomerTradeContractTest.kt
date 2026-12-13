package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.CustomerTradeStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CustomerTradeContractTest {
    private val date = "2026-12-14T00:00:00Z"
    private val pending = CustomerTradeAccountDto("کارگاه نمونه", "PENDING", 3, date, null)

    @Test fun noApplicationAndPendingAndApprovedAreDistinctStates() {
        assertNull(CustomerTradeEnvelopeDto(null).toDomainOrNull()?.trade)
        assertEquals(CustomerTradeStatus.PENDING, pending.toDomainOrNull()?.status)
        assertEquals(CustomerTradeStatus.APPROVED, pending.copy(status = "APPROVED", reviewedAt = date).toDomainOrNull()?.status)
        assertEquals(CustomerTradeStatus.REJECTED, pending.copy(status = "REJECTED", reviewedAt = date).toDomainOrNull()?.status)
        assertEquals(CustomerTradeStatus.REVOKED, pending.copy(status = "REVOKED", reviewedAt = date).toDomainOrNull()?.status)
    }

    @Test fun shapeValidationNeverInventsApprovalOrAcceptsMalformedVersion() {
        assertNull(pending.copy(status = "UNKNOWN").toDomainOrNull())
        assertNull(pending.copy(status = "APPROVED").toDomainOrNull())
        assertNull(pending.copy(status = "APPROVED", reviewedAt = "2025-01-01T00:00:00Z").toDomainOrNull())
        assertNull(pending.copy(version = 0).toDomainOrNull())
        assertNull(checkedBusinessName("نام\tکارگاه"))
        assertNull(checkedBusinessName("x".repeat(121)))
        assertEquals("کارگاه تهران", checkedBusinessName("  کارگاه تهران  "))
    }

    @Test fun applicationUsesCustomerRouteAndOptimisticVersionWithNoApprovalAction() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(CustomerTradeApi::class.java)
            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"trade":null}}""").build())
            assertNull(api.account().body()?.data?.trade)
            assertEquals("GET", server.takeRequest().method)
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"trade":{"businessName":"کارگاه نمونه","status":"PENDING","version":1,"submittedAt":"$date","reviewedAt":null}}}""",
            ).build())
            val response = api.submit("trade-key", CustomerTradeApplicationDto("کارگاه نمونه", 0))
            assertEquals("PENDING", response.body()?.data?.trade?.status)
            val submit = server.takeRequest()
            assertEquals("PUT", submit.method)
            assertEquals("/api/v1/customers/me/trade", submit.target)
            assertEquals("trade-key", submit.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"businessName":"کارگاه نمونه","expectedVersion":0}"""),
                json.parseToJsonElement(submit.body?.utf8().orEmpty()))
        }
    }
}
