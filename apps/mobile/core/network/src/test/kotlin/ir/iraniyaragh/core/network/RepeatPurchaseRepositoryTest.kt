package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.ReconciliationScheduler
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

class RepeatPurchaseRepositoryTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val sessions = FakeSessionManager()
    private val store = Store()

    @Test fun signedOutOrInvalidOrderNeverPosts() = runTest {
        MockWebServer().use { server ->
            server.start()
            val repo = repository(server)
            assertEquals("CUSTOMER_ACCOUNT_REQUIRED", (repo.reorder("order-1") as AppResult.Failure).error.code)
            assertEquals("INVALID_REQUEST", (repo.reorder("order/1") as AppResult.Failure).error.code)
            assertEquals(0, server.requestCount)
        }
    }

    @Test fun explicitRetryReusesTheExistingKeyAndPublishesOnlyAConfirmedCart() = runTest {
        MockWebServer().use { server ->
            server.start()
            establish()
            val repo = repository(server)
            server.enqueue(MockResponse.Builder().code(503).build())
            assertTrue(repo.reorder("order-1") is AppResult.Failure)
            assertNull(repo.cart.value)
            val first = server.takeRequest()
            assertEquals("POST", first.method)
            assertEquals("/api/v1/cart/reorder/order-1", first.target)
            assertEquals("user:fixture-user:order:order-1", store.pending?.scope)

            server.enqueue(MockResponse.Builder().code(201).body(
                """{"data":{"cart":{"id":"customer-cart","version":8,"lines":[{"variantId":"sku-1","quantity":2,"title":"Fixture","sku":"REF","unitPrice":{"amount":"300","currency":"IRR"},"lineTotal":{"amount":"600","currency":"IRR"},"available":20}],"quote":{"subtotal":{"amount":"600","currency":"IRR"},"shipping":{"amount":"0","currency":"IRR"},"total":{"amount":"600","currency":"IRR"},"currency":"IRR","pricePolicyRevision":"p1","quotedAt":"2026-12-14T00:00:00Z"}}}}""",
            ).build())
            val outcome = repo.reorder("order-1") as AppResult.Success
            assertEquals(8, outcome.data.version)
            assertEquals(2, outcome.data.lines.single().quantity)
            assertEquals(outcome.data, repo.cart.value)
            val retry = server.takeRequest()
            assertEquals("local-fixture-key", first.headers["Idempotency-Key"])
            assertEquals(first.headers["Idempotency-Key"], retry.headers["Idempotency-Key"])
            assertEquals(first.target, retry.target)
            assertEquals(IdempotencyOperationState.SUCCEEDED, store.pending?.state)
        }
    }

    @Test fun preventsReplayAfterTheServerIdempotencyWindow() = runTest {
        MockWebServer().use { server ->
            server.start()
            establish()
            val orderScope = "user:fixture-user:order:order-1"
            store.reserve(CART_REORDER_KIND, orderScope, "reorder:order-1", "{}")
            store.pending = store.pending?.copy(attempts = 1, createdAt = 0L)
            val repo = repository(server)
            assertEquals("REORDER_REVIEW_CART", (repo.reorder("order-1") as AppResult.Failure).error.code)
            assertEquals(0, server.requestCount)
        }
    }

    private fun establish() = sessions.establish(NativeSession(
        AccessToken("fixture-access-token"), RefreshToken("fixture-refresh-token"),
        Instant.parse("2026-12-15T00:00:00Z"), fakePrincipal(),
    ))

    private fun repository(server: MockWebServer): CartRepositoryImpl {
        val retrofit = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
        return CartRepositoryImpl(
            retrofit.create(GuestCartApi::class.java), retrofit.create(CartApi::class.java), json, sessions,
            GuestCartCookieJar(),
            IdempotencyRunner(store, object : ReconciliationScheduler {
                override fun enqueue() = error("repeat purchase should not schedule background replays")
            }),
            store,
        )
    }

    private class Store : IdempotencyStore {
        var pending: IdempotencyOperation? = null
        override suspend fun reserve(kind: String, scope: String, fingerprint: String, payload: String): IdempotencyOperation {
            pending?.takeIf { it.scope == scope && it.state == IdempotencyOperationState.PENDING }?.let { return it }
            val now = System.currentTimeMillis()
            return IdempotencyOperation("local-fixture-key", kind, scope, fingerprint, IdempotencyOperationState.PENDING,
                0, now, now, null, payload).also { pending = it }
        }
        override suspend fun markSucceeded(key: String) { pending = pending?.copy(state = IdempotencyOperationState.SUCCEEDED) }
        override suspend fun markFailed(key: String, error: String) {
            pending = pending?.copy(state = IdempotencyOperationState.FAILED, lastError = error)
        }
        override suspend fun recordAttempt(key: String) { pending = pending?.let { it.copy(attempts = it.attempts + 1) } }
        override suspend fun recoverable() = listOfNotNull(pending)
        override suspend fun find(kind: String, scope: String) = pending?.takeIf { it.kind == kind && it.scope == scope }
        override suspend fun updatePayload(key: String, payload: String) { pending = pending?.copy(payload = payload) }
    }
}
