package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.SessionEvent
import ir.iraniyaragh.core.model.SessionEventBus
import ir.iraniyaragh.core.model.SessionEventReason
import ir.iraniyaragh.core.model.StoredSession
import ir.iraniyaragh.core.security.SessionAuthorization
import ir.iraniyaragh.core.security.SessionTokenStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.UUID

class AuthTransportTest {
    @Test
    fun successfulRefreshUpdatesStoreWithoutChangingGeneration() {
        val store = FakeStore()
        val refreshed = fixtureSession(refreshToken = "fixture-refreshed-token")
        val coordinator = SingleFlightRefreshCoordinator(
            FakeRefresher(AppResult.Success(refreshed)),
            store,
            FakeEventBus(),
        )

        val result = coordinator.refreshOnce()

        assertTrue(result is AppResult.Success)
        assertEquals(refreshed.refreshToken, store.session?.refreshToken)
        assertEquals("fixture-generation", store.session?.generation)
        assertEquals(refreshed.accessToken, store.accessToken)
        assertEquals(0, store.clearCount)
    }

    @Test
    fun refreshFailureClearsSessionAndPublishesReplay() {
        val store = FakeStore()
        val events = FakeEventBus()
        val coordinator = SingleFlightRefreshCoordinator(
            FakeRefresher(
                AppResult.Failure(
                    AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_REPLAYED"),
                ),
            ),
            store,
            events,
        )

        val result = coordinator.refreshOnce()

        assertTrue(result is AppResult.Failure)
        assertEquals(1, store.clearCount)
        assertEquals(listOf(SessionEventReason.REPLAY_DETECTED), events.published.map { it.reason })
    }

    @Test
    fun missingStoredSessionFailsClosedWithoutRefresh() {
        val store = FakeStore().apply { session = null }
        val refresher = FakeRefresher(AppResult.Success(fixtureSession()))
        val coordinator = SingleFlightRefreshCoordinator(refresher, store, FakeEventBus())

        val result = coordinator.refreshOnce()

        assertTrue(result is AppResult.Failure)
        assertEquals(0, refresher.calls)
    }

    @Test
    fun lateRefreshRejectionCannotSignOutANewCustomer() {
        val store = FakeStore()
        val events = FakeEventBus()
        val old = store.session!!
        val next = fixtureSession(userId = "customer-b")
        val refresher = object : TokenRefresher {
            override fun refresh(credentials: StoredSession): AppResult<NativeSession> {
                assertEquals(old, credentials)
                store.establishSession(next)
                return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_REPLAYED"))
            }
        }
        assertTrue(SingleFlightRefreshCoordinator(refresher, store, events).refreshOnce(old.generation) is AppResult.Failure)
        assertEquals("customer-b", store.session?.userId)
        assertEquals(0, store.clearCount)
        assertTrue(events.published.isEmpty())
    }

    @Test
    fun lateRefreshSuccessCannotReplaceNewCustomerCredentials() {
        val store = FakeStore()
        val old = store.session!!
        val next = fixtureSession("fixture-b-token", "customer-b")
        val refresher = object : TokenRefresher {
            override fun refresh(credentials: StoredSession): AppResult<NativeSession> {
                assertEquals(old, credentials)
                store.establishSession(next)
                return AppResult.Success(fixtureSession("fixture-a-rotated-token"))
            }
        }
        val coordinator = SingleFlightRefreshCoordinator(refresher, store, FakeEventBus())
        assertTrue(coordinator.refreshOnce(old.generation) is AppResult.Failure)
        assertEquals("customer-b", store.session?.userId)
        assertEquals(next.refreshToken, store.session?.refreshToken)
        assertTrue(coordinator.refreshOnce(old.generation) is AppResult.Failure)
        assertEquals(next.refreshToken, store.session?.refreshToken)
    }

    private fun fixtureSession(refreshToken: String = "fixture-refresh-token", userId: String = "fixture-user"): NativeSession = NativeSession(
        accessToken = AccessToken("fixture-access-token"),
        refreshToken = RefreshToken(refreshToken),
        refreshExpiresAt = Instant.parse("2026-01-08T00:00:00Z"),
        principal = ir.iraniyaragh.core.testing.fakePrincipal().copy(userId = userId),
    )

    private class FakeStore : SessionTokenStore {
        override var accessToken: AccessToken? = AccessToken("fixture-access-token")
        var session: StoredSession? = StoredSession(
            refreshToken = RefreshToken("fixture-refresh-token"),
            instanceId = InstanceId.generate(),
            refreshExpiresAt = Instant.parse("2026-01-08T00:00:00Z"),
            generation = "fixture-generation",
            userId = "fixture-user",
        )
        var clearCount = 0
            private set

        override fun getOrCreateInstanceId(): InstanceId = session?.instanceId ?: InstanceId.generate()

        override fun establishSession(session: NativeSession): StoredSession = StoredSession(
            refreshToken = session.refreshToken,
            instanceId = getOrCreateInstanceId(),
            refreshExpiresAt = session.refreshExpiresAt,
            generation = UUID.randomUUID().toString(),
            userId = session.principal.userId,
        ).also { this.session = it }

        override fun authorization() = SessionAuthorization(session?.generation, accessToken)

        override fun updateSession(expectedGeneration: String, session: NativeSession): StoredSession? {
            val next = session
            val current = this.session ?: return null
            if (current.generation != expectedGeneration || next.principal.userId != current.userId) return null
            this.session = current.copy(
                refreshToken = next.refreshToken,
                refreshExpiresAt = next.refreshExpiresAt,
                userId = next.principal.userId,
            )
            accessToken = next.accessToken
            return this.session
        }

        override fun readSession(): StoredSession? = session

        override fun clearIfCurrent(expectedGeneration: String): Boolean {
            if (session?.generation != expectedGeneration) return false
            clear()
            return true
        }

        override fun clear() {
            clearCount += 1
            session = null
            accessToken = null
        }
    }

    private class FakeRefresher(private val result: AppResult<NativeSession>) : TokenRefresher {
        var calls = 0
            private set

        override fun refresh(credentials: StoredSession): AppResult<NativeSession> {
            calls += 1
            return result
        }
    }

    private class FakeEventBus : SessionEventBus {
        private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 16)
        override val events: SharedFlow<SessionEvent> = _events
        val published = mutableListOf<SessionEvent>()

        override fun publish(event: SessionEvent) {
            published += event
            _events.tryEmit(event)
        }
    }
}
