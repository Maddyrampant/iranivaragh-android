package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.CommerceWatchKind
import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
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

class CommerceAlertsContractTest {
    @Test fun trustsSeparateFlagsAndExactSelectedWatchIds() {
        val dto = CommerceAlertPrefsDto(
            CommerceAlertAvailabilityDto(false, true, false), true,
            listOf(CommerceWatchDto("sku-a", "PRICE"), CommerceWatchDto("sku-b", "STOCK")),
        )
        val data = requireNotNull(dto.toDomainOrNull())
        assertFalse(data.available.cart)
        assertTrue(data.cart)
        assertTrue(data.watches("sku-a", CommerceWatchKind.PRICE))
        assertFalse(data.watches("sku-a", CommerceWatchKind.STOCK))
        assertNull(dto.copy(watches = listOf(CommerceWatchDto("sku-a", "PUSH"))).toDomainOrNull())
        assertNull(dto.copy(watches = listOf(CommerceWatchDto("../admin", "STOCK"))).toDomainOrNull())
        assertNull(dto.copy(watches = dto.watches + dto.watches.first()).toDomainOrNull())
    }

    @Test fun usesOnlyCustomerSettingsEndpointsWithExplicitBooleanAndIdempotencyKey() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(CommerceAlertsApi::class.java)
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"preferences":{"enabled":{"stock":false,"price":false,"cart":true},"cart":false,"watches":[]}}}""",
            ).build())
            assertEquals(false, api.preferences().body()?.data?.preferences?.cart)
            assertEquals("/api/v1/notifications/commerce", server.takeRequest().target)
            repeat(2) { server.enqueue(MockResponse.Builder().code(409).build()) }
            assertEquals(409, api.cart("cart-test-key", CommerceAlertToggleDto(true)).code())
            val cart = server.takeRequest()
            assertEquals("PUT", cart.method)
            assertEquals("/api/v1/notifications/commerce/cart", cart.target)
            assertEquals("cart-test-key", cart.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"enabled":true}"""), json.parseToJsonElement(cart.body?.utf8().orEmpty()))
            assertEquals(409, api.watch("v-fixture", "watch-test-key", CommerceWatchToggleDto("STOCK", false)).code())
            val watch = server.takeRequest()
            assertEquals("PUT", watch.method)
            assertEquals("/api/v1/notifications/commerce/watch/v-fixture", watch.target)
            assertEquals("watch-test-key", watch.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"kind":"STOCK","enabled":false}"""), json.parseToJsonElement(watch.body?.utf8().orEmpty()))
        }
    }

    @Test fun anUncertainOptInDoesNotPreventExplicitOptOut() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val session = FakeSessionManager().also {
            it.establish(NativeSession(AccessToken("fixture-access-token"), RefreshToken("fixture-refresh-token"),
                Instant.parse("2026-12-16T00:00:00Z"), fakePrincipal()))
        }
        val store = RecordingStore()
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(CommerceAlertsApi::class.java)
            val repo = CommerceAlertsRepositoryImpl(api, json, session, store)
            server.enqueue(MockResponse.Builder().code(503).build())
            assertTrue(repo.setCart(true) is AppResult.Failure)
            val first = server.takeRequest()
            assertEquals(IdempotencyOperationState.PENDING, store.values.values.single().state)

            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"preferences":{"enabled":{"stock":false,"price":false,"cart":true},"cart":false,"watches":[]}}}""",
            ).build())
            assertEquals(false, (repo.setCart(false) as AppResult.Success).data.cart)
            val second = server.takeRequest()
            assertNotEquals(first.headers["Idempotency-Key"], second.headers["Idempotency-Key"])
            assertEquals(IdempotencyOperationState.FAILED, store.values[first.headers["Idempotency-Key"]]?.state)
            assertEquals(IdempotencyOperationState.SUCCEEDED, store.values[second.headers["Idempotency-Key"]]?.state)
        }
    }

    @Test fun inboxMarketingConsentIsReadOnlyUntilAnExplicitOptInOrOptOut() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val session = FakeSessionManager()
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(CommerceAlertsApi::class.java)
            val repository = CommerceAlertsRepositoryImpl(api, json, session, RecordingStore())
            assertTrue(repository.campaignConsent() is AppResult.Failure)
            assertTrue(repository.setCampaignConsent(true) is AppResult.Failure)
            assertEquals(0, server.requestCount)
            session.establish(NativeSession(AccessToken("fixture-access-token"), RefreshToken("fixture-refresh-token"),
                Instant.parse("2026-12-16T00:00:00Z"), fakePrincipal()))
            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"enabled":false}}""").build())
            assertEquals(false, (repository.campaignConsent() as AppResult.Success).data)
            val read = server.takeRequest()
            assertEquals("GET", read.method)
            assertEquals("/api/v1/notifications/campaigns/me", read.target)
            assertEquals(1, server.requestCount)
            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"enabled":true}}""").build())
            assertEquals(true, (repository.setCampaignConsent(true) as AppResult.Success).data)
            val write = server.takeRequest()
            assertEquals("PUT", write.method)
            assertEquals("/api/v1/notifications/campaigns/me", write.target)
            assertEquals(json.parseToJsonElement("""{"enabled":true}"""), json.parseToJsonElement(write.body?.utf8().orEmpty()))
            assertNotNull(write.headers["Idempotency-Key"])
            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"enabled":true}}""").build())
            assertTrue(repository.setCampaignConsent(false) is AppResult.Failure)
        }
    }

    private class RecordingStore : IdempotencyStore {
        val values = linkedMapOf<String, IdempotencyOperation>()
        override suspend fun reserve(kind: String, scope: String, fingerprint: String, payload: String): IdempotencyOperation {
            values.values.firstOrNull { it.kind == kind && it.scope == scope && it.state == IdempotencyOperationState.PENDING }
                ?.let { return it }
            val key = "test-command-${values.size + 1}"
            return IdempotencyOperation(key, kind, scope, fingerprint, IdempotencyOperationState.PENDING, 0,
                0L, 0L, null, payload).also { values[key] = it }
        }
        override suspend fun markSucceeded(key: String) {
            values[key]?.let { values[key] = it.copy(state = IdempotencyOperationState.SUCCEEDED) }
        }
        override suspend fun markFailed(key: String, error: String) {
            values[key]?.let { values[key] = it.copy(state = IdempotencyOperationState.FAILED, lastError = error) }
        }
        override suspend fun recordAttempt(key: String) = Unit
        override suspend fun updatePayload(key: String, payload: String) = Unit
        override suspend fun recoverable() = emptyList<IdempotencyOperation>()
        override suspend fun find(kind: String, scope: String) = values.values.lastOrNull { it.kind == kind && it.scope == scope }
    }
}
