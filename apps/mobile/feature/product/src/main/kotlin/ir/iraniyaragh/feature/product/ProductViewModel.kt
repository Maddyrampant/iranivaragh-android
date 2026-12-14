package ir.iraniyaragh.feature.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.getOrNull
import ir.iraniyaragh.core.datastore.GuestWishlistStore
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.ReviewRepository
import ir.iraniyaragh.core.model.ReviewSummary
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.model.WishlistRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

sealed interface ProductNotice {
    data object Added : ProductNotice
    data object QuantityUpdated : ProductNotice
    data object Removed : ProductNotice
    data object QuoteChanged : ProductNotice
    data object StockConflict : ProductNotice
    data class QuantitiesAdjusted(val warnings: List<CartMergeWarning>) : ProductNotice
}

data class ProductUiState(
    val isLoading: Boolean = false,
    val detail: ProductDetail? = null,
    val error: AppError? = null,
    val showingCachedContent: Boolean = false,
    val loadedId: String? = null,
    val reviewSummary: ReviewSummary? = null,
    val selectedVariantId: String? = null,
    val quantity: Int = 1,
    val cart: CartView? = null,
    val isCartBusy: Boolean = false,
    val cartNotice: ProductNotice? = null,
    val cartError: AppError? = null,
    val wishlisted: Boolean = false,
    val isWishlistBusy: Boolean = false,
    val wishlistError: AppError? = null,
) {
    val selectedVariant: ProductVariant?
        get() = detail?.variants?.firstOrNull { it.id == selectedVariantId }

    val cartLine: ir.iraniyaragh.core.model.CartLine?
        get() = cart?.lines?.firstOrNull { it.variantId == selectedVariantId }

    val canAddToCart: Boolean
        get() = selectedVariant?.isPurchasable == true
}

@HiltViewModel
class ProductViewModel @Inject constructor(
    private val repository: CatalogRepository,
    private val cartRepository: CartRepository,
    private val wishlistRepository: WishlistRepository,
    private val reviewRepository: ReviewRepository,
    private val guestWishlistStore: GuestWishlistStore,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ProductUiState())
    val state: StateFlow<ProductUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            guestWishlistStore.slugs.collect { slugs ->
                if (sessionManager.sessionState.value == null) {
                    _state.update { state ->
                        val slug = state.detail?.product?.slug ?: return@update state
                        state.copy(wishlisted = slug in slugs)
                    }
                }
            }
        }
        viewModelScope.launch {
            sessionManager.sessionState.collectLatest { owner ->
                _state.update { it.copy(wishlisted = false, isWishlistBusy = false, wishlistError = null) }
                val slug = _state.value.detail?.product?.slug ?: return@collectLatest
                refreshWishlist(slug, owner)
            }
        }
    }

    fun load(idOrSlug: String, requestedVariantId: String? = null) {
        if (idOrSlug.isBlank()) return
        val previousState = _state.value
        val previousSelection = previousState.selectedVariantId
        val isReload = previousState.loadedId == idOrSlug
        viewModelScope.launch {
            _state.update { state ->
                if (state.loadedId == idOrSlug) {
                    state.copy(
                        isLoading = true,
                        error = null,
                        cartNotice = null,
                        cartError = null,
                        wishlistError = null,
                    )
                } else {
                    ProductUiState(isLoading = true, loadedId = idOrSlug)
                }
            }
            coroutineScope {
                val productDeferred = async { repository.product(idOrSlug) }
                val cartDeferred = async { cartRepository.get() }
                val productResult = productDeferred.await()
                val cart = cartDeferred.await().getOrNull()
                when (productResult) {
                    is AppResult.Success -> {
                        val detail = productResult.data
                        val activeVariants = detail.variants.filter { it.isActive }
                        val requested = requestedVariantId?.takeIf { it.isNotBlank() }
                        val preferred = if (isReload) previousSelection ?: requested else requested
                        val selected = activeVariants.firstOrNull { it.id == preferred }
                            ?: activeVariants.firstOrNull { it.id == previousSelection }
                            ?: activeVariants.firstOrNull { it.isPurchasable }
                            ?: activeVariants.firstOrNull()
                        val line = cart?.lines?.firstOrNull { it.variantId == selected?.id }
                        _state.update {
                            it.copy(
                                isLoading = false,
                                detail = detail,
                                error = productResult.partialFailure,
                                showingCachedContent = productResult.notModified,
                                loadedId = idOrSlug,
                                selectedVariantId = selected?.id,
                                quantity = (line?.quantity ?: 1).coerceIn(1, MAX_CART_LINE_QUANTITY),
                                cart = cart ?: it.cart,
                            )
                        }
                        refreshWishlist(detail.product.slug)
                        refreshReviewSummary(detail.product.slug)
                    }

                    is AppResult.Failure -> _state.update {
                        it.copy(
                            isLoading = false,
                            error = productResult.error,
                            cart = cart ?: it.cart,
                        )
                    }
                }
            }
        }
    }

    private fun refreshReviewSummary(slug: String) {
        viewModelScope.launch {
            val summary = reviewRepository.list(slug, page = 1).getOrNull()?.summary
            _state.update { state ->
                if (state.detail?.product?.slug == slug) {
                    state.copy(reviewSummary = summary ?: state.reviewSummary)
                } else {
                    state
                }
            }
        }
    }

    fun selectVariant(variantId: String) {
        _state.update { state ->
            val variant = state.detail?.variants?.firstOrNull { it.id == variantId && it.isActive }
                ?: return@update state
            val line = state.cart?.lines?.firstOrNull { it.variantId == variant.id }
            state.copy(
                selectedVariantId = variant.id,
                quantity = (line?.quantity ?: 1).coerceIn(1, MAX_CART_LINE_QUANTITY),
                cartNotice = null,
            )
        }
    }

    fun setQuantity(quantity: Int) {
        val state = _state.value
        val variantId = state.selectedVariantId ?: return
        val line = state.cartLine
        if (line == null) {
            _state.update { it.copy(quantity = quantity.coerceIn(1, MAX_CART_LINE_QUANTITY)) }
            return
        }
        val maxQuantity = line.available.takeIf { it > 0 }
            ?.coerceAtMost(MAX_CART_LINE_QUANTITY)
            ?: 1
        val bounded = quantity.coerceIn(1, maxQuantity)
        if (bounded == line.quantity) return
        mutateCart(ProductNotice.QuantityUpdated) { cartRepository.set(variantId, bounded) }
    }

    fun addToCart() {
        val state = _state.value
        val variant = state.selectedVariant ?: return
        if (!variant.isPurchasable || state.cartLine != null) return
        mutateCart(ProductNotice.Added) {
            cartRepository.add(variant.id, state.quantity.coerceIn(1, MAX_CART_LINE_QUANTITY))
        }
    }

    fun removeFromCart() {
        val variantId = _state.value.selectedVariantId ?: return
        if (_state.value.cartLine == null) return
        mutateCart(ProductNotice.Removed) { cartRepository.remove(variantId) }
    }

    fun toggleWishlist() {
        val state = _state.value
        val slug = state.detail?.product?.slug ?: return
        val enabled = !state.wishlisted
        val owner = sessionManager.sessionState.value
        if (state.isWishlistBusy) return
        fun stillCurrent() = sessionManager.sessionState.value == owner && _state.value.detail?.product?.slug == slug
        if (owner == null) {
            viewModelScope.launch {
                if (!stillCurrent()) return@launch
                _state.update { it.copy(isWishlistBusy = true, wishlistError = null) }
                guestWishlistStore.set(slug, enabled)
                if (stillCurrent()) _state.update { it.copy(isWishlistBusy = false, wishlisted = enabled) }
            }
            return
        }
        _state.update { it.copy(isWishlistBusy = true, wishlistError = null) }
        viewModelScope.launch {
            val wasGuestWishlisted = guestWishlistStore.slugs.first().contains(slug)
            if (!stillCurrent()) return@launch
            val result = wishlistRepository.set(owner, slug, enabled, UUID.randomUUID().toString())
            if (!stillCurrent()) return@launch
            when (result) {
                is AppResult.Success -> {
                    if (wasGuestWishlisted) guestWishlistStore.set(slug, false)
                    if (!stillCurrent()) return@launch
                    _state.update {
                        it.copy(
                            isWishlistBusy = false,
                            wishlisted = result.data.any { item -> item.slug == slug },
                        )
                    }
                }

                is AppResult.Failure -> _state.update {
                    it.copy(isWishlistBusy = false, wishlistError = result.error)
                }
            }
        }
    }

    fun dismissCartNotice() {
        _state.update { it.copy(cartNotice = null) }
    }

    fun dismissCartError() {
        _state.update { it.copy(cartError = null) }
    }

    fun dismissWishlistError() {
        _state.update { it.copy(wishlistError = null) }
    }

    private fun mutateCart(
        successNotice: ProductNotice,
        call: suspend () -> AppResult<CartOutcome>,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isCartBusy = true, cartNotice = null, cartError = null) }
            when (val result = call()) {
                is AppResult.Success -> applyCartOutcome(result.data, successNotice)
                is AppResult.Failure -> _state.update { it.copy(cartError = result.error) }
            }
            _state.update { it.copy(isCartBusy = false) }
        }
    }

    private fun applyCartOutcome(outcome: CartOutcome, successNotice: ProductNotice) {
        _state.update { state ->
            when (outcome) {
                is CartOutcome.Updated -> {
                    val line = outcome.cart.lines.firstOrNull { it.variantId == state.selectedVariantId }
                    state.copy(
                        cart = outcome.cart,
                        quantity = (line?.quantity ?: 1).coerceIn(1, MAX_CART_LINE_QUANTITY),
                        cartNotice = if (outcome.warnings.isNotEmpty()) {
                            ProductNotice.QuantitiesAdjusted(outcome.warnings)
                        } else {
                            successNotice
                        },
                    )
                }

                is CartOutcome.QuoteChanged -> {
                    val line = outcome.cart.lines.firstOrNull { it.variantId == state.selectedVariantId }
                    state.copy(
                        cart = outcome.cart,
                        quantity = (line?.quantity ?: 1).coerceIn(1, MAX_CART_LINE_QUANTITY),
                        cartNotice = ProductNotice.QuoteChanged,
                    )
                }

                is CartOutcome.StockConflict -> {
                    val cart = outcome.cart ?: state.cart
                    val line = cart?.lines?.firstOrNull { it.variantId == state.selectedVariantId }
                    state.copy(
                        cart = cart,
                        quantity = (line?.quantity ?: 1).coerceIn(1, MAX_CART_LINE_QUANTITY),
                        cartNotice = ProductNotice.StockConflict,
                    )
                }
            }
        }
    }

    private suspend fun refreshWishlist(
        slug: String,
        owner: ir.iraniyaragh.core.model.SessionIdentity? = sessionManager.sessionState.value,
    ) {
        val guestSlugs = guestWishlistStore.slugs.first()
        if (sessionManager.sessionState.value != owner) return
        if (owner == null) {
            _state.update { state ->
                if (state.detail?.product?.slug == slug) state.copy(wishlisted = slug in guestSlugs) else state
            }
            return
        }
        val result = wishlistRepository.get(owner)
        if (sessionManager.sessionState.value != owner) return
        when (result) {
            is AppResult.Success -> _state.update { state ->
                if (state.detail?.product?.slug == slug) {
                    state.copy(wishlisted = slug in guestSlugs || result.data.any { it.slug == slug })
                } else {
                    state
                }
            }

            is AppResult.Failure -> Unit
        }
    }

}

internal const val MAX_CART_LINE_QUANTITY = 999_999

private val ProductVariant.isPurchasable: Boolean
    get() = isActive && (stockStatus == StockStatus.IN_STOCK || stockStatus == StockStatus.LOW_STOCK)
