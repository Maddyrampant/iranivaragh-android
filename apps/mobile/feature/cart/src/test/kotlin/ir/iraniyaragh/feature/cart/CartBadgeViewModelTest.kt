package ir.iraniyaragh.feature.cart

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartLine
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartQuote
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.CustomerPrincipal
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.testing.FakeSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.math.BigInteger
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CartBadgeViewModelTest {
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
    fun `counts total quantity across cart lines`() = runTest(dispatcher) {
        val repository = FakeCartRepository(cart(2, 3))
        val viewModel = CartBadgeViewModel(repository, FakeSessionManager())

        advanceUntilIdle()

        assertEquals(5, viewModel.itemCount.value)
        assertEquals(0, repository.getCalls)
    }

    @Test
    fun `follows repository cart updates`() = runTest(dispatcher) {
        val repository = FakeCartRepository(cart(1, 2))
        val viewModel = CartBadgeViewModel(repository, FakeSessionManager())
        advanceUntilIdle()

        repository.publish(cart(4))
        advanceUntilIdle()

        assertEquals(4, viewModel.itemCount.value)
    }

    @Test
    fun `loads cart when repository has no snapshot`() = runTest(dispatcher) {
        val repository = FakeCartRepository(null)
        val viewModel = CartBadgeViewModel(repository, FakeSessionManager())

        advanceUntilIdle()

        assertEquals(3, viewModel.itemCount.value)
        assertEquals(1, repository.getCalls)
    }

    @Test
    fun `reloads cart when session changes`() = runTest(dispatcher) {
        val sessionManager = FakeSessionManager()
        val repository = FakeCartRepository(cart(2, 3))
        val viewModel = CartBadgeViewModel(repository, sessionManager)
        advanceUntilIdle()
        assertEquals(5, viewModel.itemCount.value)

        repository.setCurrent(cart(1))
        sessionManager.establish(nativeSession())
        advanceUntilIdle()

        assertEquals(1, viewModel.itemCount.value)
        assertEquals(1, repository.getCalls)
        assertEquals(1, repository.syncCalls)
    }

    @Test
    fun `empty cart has zero count`() = runTest(dispatcher) {
        val viewModel = CartBadgeViewModel(FakeCartRepository(cart()), FakeSessionManager())

        advanceUntilIdle()

        assertEquals(0, viewModel.itemCount.value)
    }

    private class FakeCartRepository(initial: CartView?) : CartRepository {
        private var current = initial ?: cart(3)
        private val cartState = MutableStateFlow(initial)
        override val cart: StateFlow<CartView?> = cartState.asStateFlow()
        var getCalls = 0
        var syncCalls = 0

        fun publish(cart: CartView) {
            current = cart
            cartState.value = cart
        }

        fun setCurrent(cart: CartView) {
            current = cart
        }

        override suspend fun get(): AppResult<CartView> {
            getCalls += 1
            cartState.value = current
            return AppResult.Success(current)
        }

        override suspend fun add(variantId: String, quantity: Int): AppResult<CartOutcome> = unused()

        override suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome> = unused()

        override suspend fun remove(variantId: String): AppResult<CartOutcome> = unused()

        override suspend fun applyCoupon(code: String): AppResult<CartOutcome> = unused()

        override suspend fun removeCoupon(): AppResult<CartOutcome> = unused()

        override suspend fun syncAfterLogin(): AppResult<CartOutcome> {
            syncCalls += 1
            return when (val result = get()) {
                is AppResult.Success -> AppResult.Success(CartOutcome.Updated(result.data))
                is AppResult.Failure -> result
            }
        }

        private fun unused(): AppResult<CartOutcome> =
            AppResult.Failure(AppError(AppErrorKind.UNKNOWN, code = "UNUSED"))
    }
}

private fun cart(vararg quantities: Int): CartView = CartView(
    id = "cart-1",
    version = 1,
    lines = quantities.mapIndexed { index, quantity ->
        CartLine(
            variantId = "v$index",
            quantity = quantity,
            title = "Product $index",
            sku = "sku-$index",
            unitPrice = Money(BigInteger.valueOf(12_000)),
            lineTotal = Money(BigInteger.valueOf(12_000L * quantity)),
            available = quantity,
        )
    },
    quote = CartQuote(
        subtotal = Money(BigInteger.ZERO),
        shipping = Money(BigInteger.ZERO),
        total = Money(BigInteger.ZERO),
        currency = "IRR",
        pricePolicyRevision = "rev-1",
        quotedAt = "2026-12-03T00:00:00Z",
    ),
    promotion = null,
    updatedAt = null,
)

private fun nativeSession(): NativeSession = NativeSession(
    accessToken = AccessToken("access-token"),
    refreshToken = RefreshToken("refresh-token"),
    refreshExpiresAt = Instant.parse("2026-12-03T00:10:00Z"),
    principal = CustomerPrincipal(
        userId = "user-1",
        sessionId = "session-1",
        authenticatedAt = Instant.parse("2026-12-03T00:00:00Z"),
        accessExpiresAt = Instant.parse("2026-12-03T00:10:00Z"),
    ),
)
