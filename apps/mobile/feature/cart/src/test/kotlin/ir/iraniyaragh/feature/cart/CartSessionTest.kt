package ir.iraniyaragh.feature.cart

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.GuestCouponDraftStore
import ir.iraniyaragh.core.model.*
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.fakePrincipal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.math.BigInteger

@OptIn(ExperimentalCoroutinesApi::class)
class CartSessionTest {
    private val dispatcher = StandardTestDispatcher()
    private val sessions = FakeSessionManager()
    private val carts = MutableStateFlow<CartView?>(null)
    private var guest = CompletableDeferred<CartView>()
    private var account = CompletableDeferred<CartView>()
    private val oldCoupon = CompletableDeferred<CartView>()
    private val quantity = CompletableDeferred<CartView>()
    private var getCalls = 0
    private var mergeCalls = 0
    private var quantityCalls = 0
    private var couponCalls = 0
    private val savedCoupons = MutableStateFlow<String?>(null)
    private var lastAppliedCoupon: String? = null

    @Before fun initMain() = Dispatchers.setMain(dispatcher)
    @After fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `account replaces guest in flight without a competing account read`() = runTest(dispatcher) {
        val model = model()
        runCurrent()
        assertEquals(1, getCalls)
        assertTrue(model.state.value.isLoading)

        login("A")
        runCurrent()
        guest.complete(cart("guest"))
        runCurrent()
        assertNull(model.state.value.cart)
        assertEquals("A", model.state.value.owner?.userId)
        assertEquals(1, mergeCalls)
        assertEquals(1, getCalls)

        account.complete(cart("A"))
        runCurrent()
        assertEquals("A", model.state.value.cart?.id)
        assertFalse(model.state.value.isLoading)
    }

    @Test
    fun `old coupon cannot replace another account or finish its in-flight quantity action`() = runTest(dispatcher) {
        login("A")
        account.complete(cart("A"))
        val model = model()
        runCurrent()
        model.onCouponChange("OLD-COUPON")
        model.applyCoupon()
        runCurrent()
        assertEquals(1, couponCalls)

        sessions.signOut()
        model.setQuantity("variant", 3)
        assertEquals(0, quantityCalls)
        runCurrent()
        assertNull(model.state.value.cart)
        assertEquals("", model.state.value.couponCode)
        assertNull(model.state.value.owner)

        account = CompletableDeferred<CartView>().apply { complete(cart("B")) }
        login("B")
        runCurrent()
        assertEquals("B", model.state.value.cart?.id)
        model.setQuantity("variant", 3)
        runCurrent()
        assertEquals(1, quantityCalls)
        oldCoupon.complete(cart("A-late"))
        runCurrent()
        assertEquals("B", model.state.value.cart?.id)
        assertTrue(model.state.value.isMutating)
        assertEquals("", model.state.value.couponCode)

        quantity.complete(cart("B", quantity = 3))
        runCurrent()
        assertEquals(3, model.state.value.cart?.lines?.single()?.quantity)
        assertFalse(model.state.value.isMutating)
    }

    @Test
    fun `guest draft is restored for review only after customer cart merge`() = runTest(dispatcher) {
        val guestModel = model()
        guest.complete(cart("guest"))
        guestModel.configureGuestCouponDraft(true)
        runCurrent()
        guestModel.onCouponChange(" SAVE-۱۰ ")
        guestModel.saveGuestCouponDraft()
        runCurrent()
        assertEquals("SAVE-۱۰", savedCoupons.value)
        assertEquals("SAVE-۱۰", guestModel.state.value.guestCouponDraft)
        assertEquals(0, couponCalls)

        // Sign in while the draft remains in the persistent store.
        login("A")
        runCurrent()
        assertNull(guestModel.state.value.guestCouponDraft)
        assertEquals("", guestModel.state.value.couponCode)
        assertEquals("SAVE-۱۰", savedCoupons.value)
        account.complete(cart("A"))
        runCurrent()
        assertEquals("SAVE-۱۰", guestModel.state.value.couponCode)
        assertNull(savedCoupons.value)
        assertEquals(0, couponCalls)
        guestModel.applyCoupon()
        runCurrent()
        assertEquals("SAVE-۱۰", lastAppliedCoupon)
        assertEquals(1, couponCalls)
        oldCoupon.complete(cart("A"))
        runCurrent()
    }

    @Test
    fun `browser fallback does not save or transfer guest coupons`() = runTest(dispatcher) {
        val vm = model()
        guest.complete(cart("guest"))
        savedCoupons.value = "NATIVE-DRAFT"
        vm.configureGuestCouponDraft(false)
        runCurrent()
        vm.onCouponChange("SHOULD-NOT-SAVE")
        vm.saveGuestCouponDraft()
        runCurrent()
        assertNull(vm.state.value.guestCouponDraft)
        assertEquals("NATIVE-DRAFT", savedCoupons.value)
        assertEquals(0, couponCalls)
    }

    @Test
    fun `leaving customer does not expose a populated coupon field to next customer`() = runTest(dispatcher) {
        val vm = model()
        vm.configureGuestCouponDraft(true)
        savedCoupons.value = "GUEST-ONLY"
        login("A")
        account.complete(cart("A"))
        runCurrent()
        assertEquals("GUEST-ONLY", vm.state.value.couponCode)
        sessions.signOut()
        runCurrent()
        account = CompletableDeferred<CartView>().apply { complete(cart("B")) }
        login("B")
        runCurrent()
        assertEquals("", vm.state.value.couponCode)
        assertEquals("B", vm.state.value.cart?.id)
        assertEquals(0, couponCalls)
    }

    private fun login(user: String) {
        sessions.establish(NativeSession(
            accessToken = AccessToken("access-token"),
            refreshToken = RefreshToken("refresh-token"),
            refreshExpiresAt = Instant.parse("2026-01-02T00:00:00Z"),
            principal = fakePrincipal().copy(userId = user),
        ))
    }

    private fun model() = CartViewModel(
        object : CartRepository {
            override val cart = carts
            override suspend fun get(): AppResult<CartView> {
                getCalls++
                return AppResult.Success(guest.await())
            }
            override suspend fun syncAfterLogin(): AppResult<CartOutcome> {
                mergeCalls++
                return AppResult.Success(CartOutcome.Updated(account.await()))
            }
            override suspend fun applyCoupon(code: String): AppResult<CartOutcome> {
                couponCalls++
                lastAppliedCoupon = code
                return AppResult.Success(CartOutcome.Updated(oldCoupon.await()))
            }
            override suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome> {
                quantityCalls++
                return AppResult.Success(CartOutcome.Updated(this@CartSessionTest.quantity.await()))
            }
            override suspend fun add(variantId: String, quantity: Int) = error("unexpected")
            override suspend fun remove(variantId: String) = error("unexpected")
            override suspend fun removeCoupon() = error("unexpected")
        },
        sessions,
        object : CheckoutRepository {
            override suspend fun destinations() = error("unexpected")
            override suspend fun preview(address: CheckoutAddress) = error("unexpected")
            override suspend fun create(address: CheckoutAddress, shippingQuoteId: String) = error("unexpected")
        },
        object : PublicCommerceEstimateRepository {
            override suspend fun estimateShipping(lines: List<PublicEstimateRequest>, destination: DeliveryDestination?) =
                error("unexpected")
            override suspend fun estimate(request: PublicEstimateRequest) = error("unexpected")
        },
        object : CustomerCartShippingRepository {
            override suspend fun estimateShipping(owner: SessionIdentity, expectedLines: List<PublicEstimateRequest>, destination: DeliveryDestination) =
                error("unexpected")
        },
        object : GuestCouponDraftStore {
            override val draft = savedCoupons
            override suspend fun write(code: String?, stillGuest: () -> Boolean) {
                if (stillGuest()) savedCoupons.value = code
            }
            override suspend fun takeIfReady(stillOwnsCart: () -> Boolean): String? =
                if (stillOwnsCart()) savedCoupons.value.also { savedCoupons.value = null } else null
        },
    )

    private fun cart(owner: String, quantity: Int = 1): CartView {
        val zero = Money(BigInteger.ZERO)
        return CartView(
            id = owner,
            version = 1,
            lines = listOf(CartLine("variant", quantity, "Product", "sku", zero, zero, 10)),
            quote = CartQuote(zero, zero, zero, "IRR", "revision", "2026-01-01T00:00:00Z"),
            promotion = null,
            updatedAt = null,
        )
    }
}
