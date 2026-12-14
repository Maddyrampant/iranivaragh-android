package ir.iraniyaragh.feature.product

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.GuestWishlistStore
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.CartLine
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartQuote
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.OwnReview
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.ReviewEligibility
import ir.iraniyaragh.core.model.ReviewPage
import ir.iraniyaragh.core.model.ReviewRepository
import ir.iraniyaragh.core.model.ReviewSummary
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.testing.FakeCatalogRepository
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.FakeWishlistRepository
import ir.iraniyaragh.core.testing.fakePrincipal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigInteger
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProductViewModelTest {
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
    fun loadsProductAndSelectsFirstPurchasableVariantWithCartQuantity() = runTest(dispatcher) {
        val detail = detail(
            variant("v1", StockStatus.OUT_OF_STOCK),
            variant("v2", StockStatus.LOW_STOCK),
        )
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository(
            cartWith(line("v2", quantity = 2, available = 4)),
        )
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("v2", viewModel.state.value.selectedVariantId)
        assertEquals(2, viewModel.state.value.quantity)
        assertTrue(viewModel.state.value.canAddToCart)
        assertEquals(0, cart.addCalls)
    }

    @Test
    fun addsChosenQuantityToCart() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository()
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.setQuantity(3)
        viewModel.addToCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("v1" to 3, cart.lastAdd)
        assertEquals(3, viewModel.state.value.cartLine?.quantity)
        assertEquals(ProductNotice.Added, viewModel.state.value.cartNotice)
    }

    @Test
    fun surfacesStockConflictOutcome() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository().apply {
            overrideResult = AppResult.Success(
                CartOutcome.StockConflict(
                    cart = cartWith(line("v1", quantity = 1, available = 1)),
                    variantId = "v1",
                    error = AppError(AppErrorKind.CONFLICT, code = "INSUFFICIENT_STOCK"),
                ),
            )
        }
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(ProductNotice.StockConflict, viewModel.state.value.cartNotice)
        assertEquals(1, viewModel.state.value.cartLine?.quantity)
    }

    @Test
    fun reportsAdjustedQuantitiesWhenCartReturnsWarnings() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository().apply {
            overrideResult = AppResult.Success(
                CartOutcome.Updated(
                    cart = cartWith(line("v1", quantity = 2, available = 2)),
                    warnings = listOf(CartMergeWarning("v1", "QUANTITY_ADJUSTED")),
                ),
            )
        }
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.state.value.cartNotice is ProductNotice.QuantitiesAdjusted)
    }

    @Test
    fun surfacesCartFailureWithoutClearingProduct() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository().apply {
            overrideResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        }
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.cartError?.kind)
        assertEquals("yragh", viewModel.state.value.detail?.product?.slug)
    }

    @Test
    fun guestWishlistToggleIsStoredLocally() = runTest(dispatcher) {
        val store = FakeGuestWishlistStore()
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val viewModel = viewModel(catalog, FakeCartRepository(), guestStore = store)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleWishlist()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.state.value.wishlisted)
        assertEquals(listOf("yragh"), store.current)
    }

    @Test
    fun authenticatedWishlistToggleUsesRemoteRepository() = runTest(dispatcher) {
        val sessionManager = FakeSessionManager()
        val wishlist = FakeWishlistRepository().apply {
            setResult = AppResult.Success(listOf(WishlistItem("wish-1", "yragh")))
        }
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val viewModel = viewModel(
            catalog,
            FakeCartRepository(),
            wishlist = wishlist,
            sessionManager = sessionManager,
        )
        sessionManager.establish(fixtureSession())
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleWishlist()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("yragh" to true, wishlist.lastSet)
        assertTrue(viewModel.state.value.wishlisted)
    }

    @Test
    fun failedWishlistToggleSurfacesErrorAndKeepsPreviousState() = runTest(dispatcher) {
        val sessionManager = FakeSessionManager()
        val wishlist = FakeWishlistRepository().apply {
            setResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        }
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val viewModel = viewModel(
            catalog,
            FakeCartRepository(),
            wishlist = wishlist,
            sessionManager = sessionManager,
        )
        sessionManager.establish(fixtureSession())
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleWishlist()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.wishlistError?.kind)
        assertFalse(viewModel.state.value.wishlisted)
    }

    @Test
    fun outOfStockSelectionCannotBeAdded() = runTest(dispatcher) {
        val detail = detail(
            variant("v1", StockStatus.OUT_OF_STOCK),
            variant("v2", StockStatus.OUT_OF_STOCK),
        )
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository()
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("v1", viewModel.state.value.selectedVariantId)
        assertFalse(viewModel.state.value.canAddToCart)
        assertEquals(0, cart.addCalls)
    }

    @Test
    fun selectingVariantUsesItsCartQuantity() = runTest(dispatcher) {
        val detail = detail(
            variant("v1", StockStatus.IN_STOCK),
            variant("v2", StockStatus.IN_STOCK),
        )
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val cart = FakeCartRepository(cartWith(line("v2", quantity = 4, available = 8)))
        val viewModel = viewModel(catalog, cart)
        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.selectVariant("v2")

        assertEquals("v2", viewModel.state.value.selectedVariantId)
        assertEquals(4, viewModel.state.value.quantity)
        assertEquals(4, viewModel.state.value.cartLine?.quantity)
    }

    @Test
    fun requestedVariantIdIsSelectedWhenActive() = runTest(dispatcher) {
        val detail = detail(
            variant("v1", StockStatus.IN_STOCK),
            variant("v2", StockStatus.LOW_STOCK),
        )
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val viewModel = viewModel(catalog, FakeCartRepository())

        viewModel.load("yragh", requestedVariantId = "v2")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("v2", viewModel.state.value.selectedVariantId)
    }

    @Test
    fun reloadKeepsUserSelectionOverRequestedVariant() = runTest(dispatcher) {
        val detail = detail(
            variant("v1", StockStatus.IN_STOCK),
            variant("v2", StockStatus.IN_STOCK),
        )
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val viewModel = viewModel(catalog, FakeCartRepository())

        viewModel.load("yragh", requestedVariantId = "v2")
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.selectVariant("v1")

        viewModel.load("yragh", requestedVariantId = "v2")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("v1", viewModel.state.value.selectedVariantId)
    }

    @Test
    fun loadsReviewSummaryAlongsideProduct() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val reviews = FakeReviewRepository().apply {
            listResult = AppResult.Success(reviewPage(count = 8, average = 4.5))
        }
        val viewModel = viewModel(catalog, FakeCartRepository(), reviews = reviews)

        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(8, viewModel.state.value.reviewSummary?.count)
        assertEquals(4.5, viewModel.state.value.reviewSummary?.average)
        assertEquals("yragh", reviews.lastSlug)
    }

    @Test
    fun reviewSummaryFailureKeepsProductVisible() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val reviews = FakeReviewRepository().apply {
            listResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        }
        val viewModel = viewModel(catalog, FakeCartRepository(), reviews = reviews)

        viewModel.load("yragh")
        dispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.state.value.detail)
        assertNull(viewModel.state.value.reviewSummary)
    }

    @Test
    fun reviewSummaryUsesLoadedProductSlug() = runTest(dispatcher) {
        val detail = detail(variant("v1", StockStatus.IN_STOCK))
        val catalog = FakeCatalogRepository().apply { productResult = AppResult.Success(detail) }
        val reviews = FakeReviewRepository()
        val viewModel = viewModel(catalog, FakeCartRepository(), reviews = reviews)

        viewModel.load("product-id")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("yragh", reviews.lastSlug)
    }

    private fun viewModel(
        catalog: FakeCatalogRepository,
        cart: FakeCartRepository,
        wishlist: FakeWishlistRepository = FakeWishlistRepository(),
        reviews: FakeReviewRepository = FakeReviewRepository(),
        guestStore: FakeGuestWishlistStore = FakeGuestWishlistStore(),
        sessionManager: FakeSessionManager = FakeSessionManager(),
    ) = ProductViewModel(catalog, cart, wishlist, reviews, guestStore, sessionManager)

    private fun detail(vararg variants: ProductVariant): ProductDetail = ProductDetail(
        product = ProductSummary(
            id = "p1",
            name = "یراق تست",
            slug = "yragh",
            startingPrice = Money(BigInteger.valueOf(12_000)),
            previousPrice = null,
            stockStatus = StockStatus.IN_STOCK,
            image = null,
        ),
        description = null,
        brandName = null,
        categoryName = null,
        variants = variants.toList(),
        media = emptyList(),
    )

    private fun variant(id: String, status: StockStatus): ProductVariant = ProductVariant(
        id = id,
        sku = "sku-$id",
        title = id,
        salePrice = Money(BigInteger.valueOf(12_000)),
        isActive = true,
        stockStatus = status,
        attributeValues = emptyList(),
        lengthCm = null,
        widthCm = null,
        heightCm = null,
    )

    private fun cartWith(vararg lines: CartLine): CartView = CartView(
        id = null,
        version = 1,
        lines = lines.toList(),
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

    private fun line(variantId: String, quantity: Int, available: Int): CartLine = CartLine(
        variantId = variantId,
        quantity = quantity,
        title = variantId,
        sku = "sku-$variantId",
        unitPrice = Money(BigInteger.valueOf(12_000)),
        lineTotal = Money(BigInteger.valueOf(12_000L * quantity)),
        available = available,
    )

    private fun reviewPage(count: Int, average: Double?): ReviewPage = ReviewPage(
        summary = ReviewSummary(count = count, average = average, counts = emptyList()),
        items = emptyList(),
        page = 1,
        pages = 1,
        total = count,
    )

    private fun fixtureSession(): NativeSession = NativeSession(
        accessToken = AccessToken("fixture-access-token"),
        refreshToken = RefreshToken("fixture-refresh-token"),
        refreshExpiresAt = Instant.parse("2026-01-08T00:00:00Z"),
        principal = fakePrincipal(),
    )

    private class FakeReviewRepository(
        var listResult: AppResult<ReviewPage> = AppResult.Success(
            ReviewPage(
                summary = ReviewSummary(count = 0, average = null, counts = emptyList()),
                items = emptyList(),
                page = 1,
                pages = 1,
                total = 0,
            ),
        ),
    ) : ReviewRepository {
        var lastSlug: String? = null

        override suspend fun list(slug: String, page: Int, sort: String): AppResult<ReviewPage> {
            lastSlug = slug
            return listResult
        }

        override suspend fun eligibility(slug: String): AppResult<ReviewEligibility> = error("unused")

        override suspend fun create(slug: String, rating: Int, title: String?, body: String): AppResult<OwnReview> =
            error("unused")

        override suspend fun update(
            id: String,
            expectedVersion: Int,
            rating: Int,
            title: String?,
            body: String,
        ): AppResult<OwnReview> = error("unused")
    }

    private class FakeGuestWishlistStore : GuestWishlistStore {
        private val _slugs = MutableStateFlow<List<String>>(emptyList())
        override val slugs: Flow<List<String>> = _slugs.asStateFlow()
        val current: List<String> get() = _slugs.value

        override suspend fun set(slug: String, enabled: Boolean) {
            val next = _slugs.value.filter { it != slug }
            _slugs.value = if (enabled) next + slug else next
        }

        override suspend fun clearIfUnchanged(expected: List<String>, ownsSession: () -> Boolean) {
            if (!ownsSession() || expected != current) return
            _slugs.value = emptyList()
        }
    }

    private class FakeCartRepository(var currentCart: CartView = CartView(
        id = null,
        version = 1,
        lines = emptyList(),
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
    )) : CartRepository {
        private val cartState = MutableStateFlow(currentCart)
        override val cart: StateFlow<CartView?> = cartState.asStateFlow()
        var overrideResult: AppResult<CartOutcome>? = null
        var addCalls = 0
        var lastAdd: Pair<String, Int>? = null

        override suspend fun get(): AppResult<CartView> = AppResult.Success(currentCart)
            .also { cartState.value = currentCart }

        override suspend fun add(variantId: String, quantity: Int): AppResult<CartOutcome> {
            addCalls += 1
            lastAdd = variantId to quantity
            val override = overrideResult
            if (override != null) return override
            val existing = currentCart.lines.firstOrNull { it.variantId == variantId }
            val nextQuantity = (existing?.quantity ?: 0) + quantity
            val line = CartLine(
                variantId = variantId,
                quantity = nextQuantity,
                title = variantId,
                sku = "sku-$variantId",
                unitPrice = Money(BigInteger.valueOf(12_000)),
                lineTotal = Money(BigInteger.valueOf(12_000L * nextQuantity)),
                available = nextQuantity,
            )
            currentCart = currentCart.copy(
                version = currentCart.version + 1,
                lines = currentCart.lines.filterNot { it.variantId == variantId } + line,
            )
            cartState.value = currentCart
            return AppResult.Success(CartOutcome.Updated(currentCart))
        }

        override suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome> {
            val override = overrideResult
            if (override != null) return override
            currentCart = currentCart.copy(
                version = currentCart.version + 1,
                lines = currentCart.lines.map { line ->
                    if (line.variantId == variantId) line.copy(quantity = quantity) else line
                },
            )
            cartState.value = currentCart
            return AppResult.Success(CartOutcome.Updated(currentCart))
        }

        override suspend fun remove(variantId: String): AppResult<CartOutcome> {
            val override = overrideResult
            if (override != null) return override
            currentCart = currentCart.copy(
                version = currentCart.version + 1,
                lines = currentCart.lines.filterNot { it.variantId == variantId },
            )
            cartState.value = currentCart
            return AppResult.Success(CartOutcome.Updated(currentCart))
        }

        override suspend fun applyCoupon(code: String): AppResult<CartOutcome> = unused()

        override suspend fun removeCoupon(): AppResult<CartOutcome> = unused()

        override suspend fun syncAfterLogin(): AppResult<CartOutcome> = unused()

        private fun unused(): AppResult<CartOutcome> =
            AppResult.Failure(AppError(AppErrorKind.UNKNOWN, code = "UNUSED"))
    }
}
