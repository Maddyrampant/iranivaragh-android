package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.LoyaltyEntryKind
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

class LoyaltyContractTest {
    private val now = "2026-12-14T00:00:00Z"
    private val code = "aa".repeat(16)
    private val entry = LoyaltyEntryDto("event-1", "PURCHASE_REVERSAL", "-3", now)
    private val dto = LoyaltyAccountDto(LoyaltyRulesDto("15000000", 5, "90000000"), "-2", code, false, listOf(entry))

    @Test fun exactPointsReflectReversalsWithoutTreatingThemAsMoney() {
        val account = requireNotNull(dto.toDomainOrNull())
        assertEquals("-2", account.balance.toString())
        assertEquals("15000000", account.purchaseUnitIrr.toString())
        assertEquals(LoyaltyEntryKind.PURCHASE_REVERSAL, account.recent.single().kind)
        assertEquals("-3", account.recent.single().points.toString())
        assertEquals(Instant.parse(now), account.recent.single().createdAt)
        assertEquals(code, account.inviteCode)
    }

    @Test fun incompleteOrInvalidRulesAndHistoryDoNotMakeUpANewBalance() {
        assertNull(dto.copy(balance = "2.5").toDomainOrNull())
        assertNull(dto.copy(rules = dto.rules.copy(referralFloorIrr = null)).toDomainOrNull())
        assertNull(dto.copy(rules = dto.rules.copy(purchaseUnitIrr = "-1")).toDomainOrNull())
        assertNull(dto.copy(inviteCode = "malformed").toDomainOrNull())
        assertNull(dto.copy(recent = listOf(entry, entry)).toDomainOrNull())
        assertNull(dto.copy(recent = listOf(entry.copy(createdAt = "unknown"))).toDomainOrNull())
        assertNull(dto.copy(recent = listOf(entry.copy(kind = "REDEMPTION"))).toDomainOrNull())
    }

    @Test fun actionsAreCustomerOnlyAndUseDedicatedAuthenticatedApiContracts() = runTest {
        val store = Store()
        val sessions = FakeSessionManager()
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(LoyaltyApi::class.java)
            val repository = LoyaltyRepositoryImpl(api, json, sessions, store)

            assertTrue(repository.account() is AppResult.Failure)
            assertTrue(repository.createInvite() is AppResult.Failure)
            assertTrue(repository.registerReferral(code) is AppResult.Failure)
            assertEquals(0, server.requestCount)
            sessions.establish(NativeSession(AccessToken("fixture-access-token"), RefreshToken("fixture-refresh-token"),
                Instant.parse(now), fakePrincipal()))
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"rules":{"purchaseUnitIrr":null,"referralBonus":5,"referralFloorIrr":"90000000"},"balance":"0","inviteCode":null,"referralRegistered":false,"recent":[]}}""",
            ).build())
            val account = (repository.account() as AppResult.Success).data
            assertEquals(0, account.balance.signum())
            assertEquals("/api/v1/loyalty/me", server.takeRequest().target)

            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"code":"$code"}}""").build())
            assertEquals(code, (repository.createInvite() as AppResult.Success).data)
            val invite = server.takeRequest()
            assertEquals("/api/v1/loyalty/me/invite", invite.target)
            assertEquals("POST", invite.method)
            assertEquals("test-LOYALTY_INVITE", invite.headers["Idempotency-Key"])

            server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"registered":true}}""").build())
            assertTrue(repository.registerReferral(code.uppercase()) is AppResult.Success)
            val attach = server.takeRequest()
            assertEquals("/api/v1/loyalty/me/referral", attach.target)
            assertEquals("test-LOYALTY_REFERRAL", attach.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"code":"$code"}"""), json.parseToJsonElement(attach.body?.utf8().orEmpty()))
            assertFalse(store.values.any { it.payload.contains(code) || it.fingerprint.contains(code) || it.scope.contains(code) })
        }
    }

    private class Store : IdempotencyStore {
        val values = mutableListOf<IdempotencyOperation>()
        override suspend fun reserve(kind: String, scope: String, fingerprint: String, payload: String) =
            IdempotencyOperation("test-$kind", kind, scope, fingerprint, IdempotencyOperationState.PENDING, 0,
                0L, 0L, null, payload).also(values::add)
        override suspend fun markSucceeded(key: String) = Unit
        override suspend fun markFailed(key: String, error: String) = Unit
        override suspend fun recordAttempt(key: String) = Unit
        override suspend fun updatePayload(key: String, payload: String) = Unit
        override suspend fun recoverable() = emptyList<IdempotencyOperation>()
        override suspend fun find(kind: String, scope: String) = null
    }
}
