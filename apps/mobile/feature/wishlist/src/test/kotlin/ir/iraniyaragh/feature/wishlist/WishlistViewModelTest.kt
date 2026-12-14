package ir.iraniyaragh.feature.wishlist

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.GuestWishlistStore
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.WishlistRepository
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.FakeWishlistRepository
import ir.iraniyaragh.core.testing.fakePrincipal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun guestTogglesAreStoredLocally() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        val repository = FakeWishlistRepository()
        val viewModel = WishlistViewModel(repository, store, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.toggle("slug-a", true)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(WishlistEntry("slug-a", isLocal = true)), viewModel.state.value.entries)
        assertEquals(0, repository.mergeCalls)
    }

    @Test
    fun signingInMergesGuestSlugs() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        store.set("slug-a", true)
        val repository = FakeWishlistRepository().apply {
            mergeResult = AppResult.Success(listOf(WishlistItem("wish-1", "slug-a")))
        }
        val sessionManager = FakeSessionManager()
        val viewModel = WishlistViewModel(repository, store, sessionManager)
        dispatcher.scheduler.advanceUntilIdle()
        sessionManager.establish(fixtureSession())
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("slug-a"), repository.lastMerge)
        assertEquals(1, repository.mergeCalls)
        assertEquals(1, store.clearCount)
        assertEquals(listOf(WishlistEntry("slug-a", isLocal = false)), viewModel.state.value.entries)
    }

    @Test
    fun failedMergeKeepsGuestSlugs() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        store.set("slug-a", true)
        val repository = FakeWishlistRepository().apply {
            mergeResult = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        }
        val sessionManager = FakeSessionManager()
        val viewModel = WishlistViewModel(repository, store, sessionManager)
        dispatcher.scheduler.advanceUntilIdle()
        sessionManager.establish(fixtureSession())
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("AUTH_SESSION_INVALID", viewModel.state.value.error?.code)
        assertEquals(0, store.clearCount)
        assertNull(viewModel.state.value.error?.retryAfterSeconds)
    }

    @Test
    fun delayedWishlistCannotCrossCustomerSessions() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        val sessions = FakeSessionManager()
        val previous = CompletableDeferred<AppResult<List<WishlistItem>>>()
        var firstOwner: SessionIdentity? = null
        val repository = object : WishlistRepository by FakeWishlistRepository() {
            override suspend fun get(owner: SessionIdentity): AppResult<List<WishlistItem>> {
                if (firstOwner == null) firstOwner = owner
                return if (owner == firstOwner) previous.await()
                    else AppResult.Success(listOf(WishlistItem("w-b", "b-only")))
            }
        }
        val vm = WishlistViewModel(repository, store, sessions)
        sessions.establish(fixtureSession("customer-a"))
        dispatcher.scheduler.runCurrent()
        sessions.signOut()
        dispatcher.scheduler.runCurrent()
        sessions.establish(fixtureSession("customer-b"))
        dispatcher.scheduler.runCurrent()
        previous.complete(AppResult.Success(listOf(WishlistItem("w-a", "a-only"))))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(WishlistEntry("b-only", false)), vm.state.value.entries)
        assertEquals(sessions.sessionState.value, vm.state.value.identity)
    }

    @Test
    fun delayedMergeDoesNotEraseGuestChoicesAfterSignOut() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        store.set("guest-old", true)
        val sessions = FakeSessionManager()
        val ack = CompletableDeferred<AppResult<List<WishlistItem>>>()
        val repository = object : WishlistRepository by FakeWishlistRepository() {
            override suspend fun merge(owner: SessionIdentity, slugs: List<String>, idempotencyKey: String) = ack.await()
        }
        val vm = WishlistViewModel(repository, store, sessions)
        dispatcher.scheduler.runCurrent()
        sessions.establish(fixtureSession())
        dispatcher.scheduler.runCurrent()
        sessions.signOut()
        dispatcher.scheduler.runCurrent()
        store.set("guest-new", true)
        ack.complete(AppResult.Success(listOf(WishlistItem("w-a", "guest-old"))))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, store.clearCount)
        assertEquals(listOf(WishlistEntry("guest-old", true), WishlistEntry("guest-new", true)), vm.state.value.entries)
        assertNull(vm.state.value.identity)
    }

    private fun fixtureSession(id: String = "fixture-user"): NativeSession = NativeSession(
        accessToken = AccessToken("fixture-access-token"),
        refreshToken = RefreshToken("fixture-refresh-token"),
        refreshExpiresAt = Instant.parse("2026-01-08T00:00:00Z"),
        principal = fakePrincipal().copy(userId = id),
    )

    private class FakeGuestWishlistStore : GuestWishlistStore {
        private val _slugs = MutableStateFlow<List<String>>(emptyList())
        override val slugs: Flow<List<String>> = _slugs.asStateFlow()
        var clearCount = 0
            private set

        override suspend fun set(slug: String, enabled: Boolean) {
            val next = _slugs.value.filter { it != slug }
            _slugs.value = if (enabled) next + slug else next
        }

        override suspend fun clearIfUnchanged(expected: List<String>, ownsSession: () -> Boolean) {
            if (!ownsSession() || expected != _slugs.value) return
            clearCount += 1
            _slugs.value = emptyList()
        }
    }
}
