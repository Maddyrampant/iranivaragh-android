package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.network.dto.MoneyDto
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

class PublicShippingCampaignTest {
    private val scheduledStart = "2026-12-12T10:00:00Z"
    private val expiry = "2026-12-22T10:00:00Z"
    private val notice = PublicShippingNoticeDto(listOf("تهران", "کرج"), MoneyDto("200000001"))
    private val campaign = PublicCampaignItemDto(
        "FREE_SHIPPING", false, scheduledStart, expiry, PublicCampaignScopeDto(true, emptyList()), notice,
    )

    @Test fun trustsOnlyExplicitPublicConditionsAndExactCampaignWindow() {
        val mapped = requireNotNull(campaign.toPublicShippingOrNull())
        assertEquals(notice.cities, mapped.cities)
        assertEquals("200000001", mapped.minimumOrder.amount.toString())
        assertFalse(mapped.isActiveAt(Instant.parse(scheduledStart).minusNanos(1)))
        assertTrue(mapped.isActiveAt(Instant.parse(scheduledStart)))
        assertTrue(mapped.isActiveAt(Instant.parse(expiry).minusNanos(1)))
        assertFalse(mapped.isActiveAt(Instant.parse(expiry)))
        assertEquals(emptyList<String>(), campaign.copy(shippingNotice = notice.copy(cities = emptyList())).toPublicShippingOrNull()?.cities)
    }

    @Test fun neverAdvertisesTargetedScheduledExpiredMalformedOrUnsupportedTerms() {
        listOf(
            campaign.copy(scheduled = true),
            campaign.copy(kind = "TIERED_UNIT_PRICE"),
            campaign.copy(scope = PublicCampaignScopeDto(false)),
            campaign.copy(scope = PublicCampaignScopeDto(true, listOf("excluded-id"))),
            campaign.copy(shippingNotice = null),
            campaign.copy(shippingNotice = notice.copy(cities = listOf("تهران", ""))),
            campaign.copy(shippingNotice = notice.copy(minimumOrder = MoneyDto("400", "USD"))),
            campaign.copy(shippingNotice = notice.copy(minimumOrder = MoneyDto("0"))),
            campaign.copy(endsAt = null),
            campaign.copy(endsAt = scheduledStart),
            campaign.copy(endsAt = "bad"),
        ).forEach { assertNull(it.toPublicShippingOrNull()) }
    }

    @Test fun usesTheSameReadOnlyPublicCampaignRouteAsTheWebsite() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"items":[{"kind":"FREE_SHIPPING","scheduled":false,"startsAt":null,"endsAt":"2026-12-22T10:00:00Z","scope":{"all":true,"exceptProductIds":[]},"shippingNotice":{"cities":["تهران","کرج"],"minimumOrder":{"amount":"200000001","currency":"IRR"}}}]}}""",
            ).build())
            val api = Retrofit.Builder()
                .baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(PublicCampaignApi::class.java)
            val result = PublicShippingCampaignRepositoryImpl(api, json).campaigns()
            assertEquals(listOf("تهران", "کرج"), (result as? AppResult.Success)?.data?.shipping?.single()?.cities)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/promotions/public", request.target)
            assertNull(request.headers["Authorization"])
            assertNull(request.headers["Cookie"])
        }
    }
}
