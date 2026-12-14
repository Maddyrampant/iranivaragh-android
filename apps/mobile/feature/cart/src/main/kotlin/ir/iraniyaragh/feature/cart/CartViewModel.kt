package ir.iraniyaragh.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.GuestCouponDraftStore
import java.io.IOException
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.CheckoutRepository
import ir.iraniyaragh.core.model.CustomerCartShippingRepository
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.PublicCommerceEstimateRepository
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CartNotice {
    data object QuoteChanged : CartNotice
    data object StockConflict : CartNotice
    data class MergeWarnings(val warnings: List<CartMergeWarning>) : CartNotice
    data object CouponRejected : CartNotice
}

data class CartUiState(
    val cart: CartView? = null,
    val isLoading: Boolean = false,
    val isMutating: Boolean = false,
    val error: AppError? = null,
    val notice: CartNotice? = null,
    val couponCode: String = "",
    val guestCouponDraft: String? = null,
    val couponInputError: CouponInputError? = null,
    val owner: SessionIdentity? = null,
)

enum class CouponInputError { SIGN_IN, FORMAT, REJECTED, UNAVAILABLE }

private val couponCodePattern = Regex("[\\p{L}\\p{N}\\p{Cf} _-]{1,64}")

internal fun formatCouponCode(input: String): String? =
    input.trim().takeIf { it.isNotBlank() && couponCodePattern.matches(it) && it.any(Char::isLetterOrDigit) }

@HiltViewModel
class CartViewModel @Inject constructor(
    private val repository: CartRepository,
    private val sessionManager: SessionManager,
    private val checkoutRepository: CheckoutRepository,
    private val publicEstimates: PublicCommerceEstimateRepository,
    private val customerShipping: CustomerCartShippingRepository,
    private val guestCouponStore: GuestCouponDraftStore,
) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState(isLoading = true))
    val state: StateFlow<CartUiState> = _state.asStateFlow()
    val customerSession = sessionManager.sessionState
    private var nativeDraftEnabled = false
    private var guestDraft: String? = null

    fun configureGuestCouponDraft(nativeLoginAvailable: Boolean) {
        nativeDraftEnabled = nativeLoginAvailable
        val owner = customerSession.value
        if (!ownsCart(owner)) return
        if (owner == null) {
            _state.update { it.copy(guestCouponDraft = guestDraft.takeIf { nativeDraftEnabled }) }
        } else if (nativeDraftEnabled) viewModelScope.launch { restoreGuestCoupon(owner) }
    }

    fun saveGuestCouponDraft() {
        val code = formatCouponCode(_state.value.couponCode)
        if (!nativeDraftEnabled || !ownsCart(null) || _state.value.cart?.lines.isNullOrEmpty()) return
        if (code == null) setCouponError(CouponInputError.FORMAT)
        else writeGuestCouponDraft(code)
    }

    fun clearGuestCouponDraft() = writeGuestCouponDraft(null)

    private fun writeGuestCouponDraft(code: String?) {
        if (!nativeDraftEnabled || !ownsCart(null)) return
        viewModelScope.launch {
            try {
                guestCouponStore.write(code) { nativeDraftEnabled && ownsCart(null) }
                if (ownsCart(null)) _state.update { it.copy(couponCode = "", couponInputError = null) }
            } catch (_: IOException) {
                if (ownsCart(null)) setCouponError(CouponInputError.UNAVAILABLE)
            }
        }
    }

    private suspend fun restoreGuestCoupon(owner: SessionIdentity) {
        fun ready(): Boolean {
            val current = _state.value
            return nativeDraftEnabled && ownsCart(owner) && !current.isLoading &&
                !current.isMutating && current.error == null && current.couponCode.isBlank() &&
                !current.cart?.lines.isNullOrEmpty() && current.cart?.promotion?.couponCode == null
        }
        if (!ready()) return
        try {
            val code = guestCouponStore.takeIfReady { ready() }?.let(::formatCouponCode) ?: return
            // Restore for review only. Never send a coupon to a different customer or to the website fallback.
            if (ready()) _state.update { it.copy(couponCode = code, couponInputError = null) }
        } catch (_: IOException) {
            if (ready()) setCouponError(CouponInputError.UNAVAILABLE)
        }
    }
    suspend fun deliveryDestinations() = checkoutRepository.destinations()

    suspend fun estimateShipping(
        lines: List<PublicEstimateRequest>,
        destination: DeliveryDestination,
    ): AppResult<BasketShippingEstimate> {
        val current = _state.value
        val owner = customerSession.value
        fun stillCurrent() = customerSession.value == owner && current.owner == owner &&
            _state.value === current && !current.isLoading && !current.isMutating &&
            (owner != null || current.cart?.promotion?.couponCode == null) &&
            current.cart?.lines?.map { PublicEstimateRequest(it.variantId, it.quantity) } == lines
        if (!stillCurrent()) return AppResult.Failure(AppError(AppErrorKind.VALIDATION))
        val result = if (owner == null) publicEstimates.estimateShipping(lines, destination)
            else customerShipping.estimateShipping(owner, lines, destination)
        return if (stillCurrent()) result else AppResult.Failure(AppError(AppErrorKind.VALIDATION))
    }

    init {
        viewModelScope.launch {
            customerSession.collectLatest { owner ->
                _state.value = CartUiState(
                    isLoading = true,
                    owner = owner,
                    guestCouponDraft = guestDraft.takeIf { owner == null && nativeDraftEnabled },
                )
                fetch(owner)
            }
        }
        viewModelScope.launch {
            guestCouponStore.draft.catch { error ->
                if (error !is IOException) throw error
            }.collect { code ->
                guestDraft = code?.let(::formatCouponCode)
                if (ownsCart(null) && nativeDraftEnabled) _state.update { it.copy(guestCouponDraft = guestDraft) }
            }
        }
    }

    fun load() {
        val owner = customerSession.value
        val current = _state.value
        if (current.owner != owner || current.isLoading || current.isMutating) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch { fetch(owner) }
    }

    private fun ownsCart(owner: SessionIdentity?) =
        customerSession.value == owner && _state.value.owner == owner

    private suspend fun fetch(owner: SessionIdentity?) {
        if (!ownsCart(owner)) return
        val result = if (owner == null) {
            when (val guest = repository.get()) {
                is AppResult.Success -> AppResult.Success(CartOutcome.Updated(guest.data))
                is AppResult.Failure -> guest
            }
        } else {
            // The account cart is loaded through merge, not a competing get().
            repository.syncAfterLogin()
        }
        if (!ownsCart(owner)) return
        when (result) {
            is AppResult.Success -> applyOutcome(result.data)
            is AppResult.Failure -> _state.update { it.copy(error = result.error) }
        }
        _state.update { it.copy(isLoading = false) }
        if (owner != null && result is AppResult.Success) restoreGuestCoupon(owner)
    }

    fun add(variantId: String) = mutate { repository.add(variantId, 1) }

    fun setQuantity(variantId: String, quantity: Int) {
        val current = _state.value
        if (!ownsCart(current.owner) || current.isLoading || current.isMutating) return
        val line = current.cart?.lines?.firstOrNull { it.variantId == variantId } ?: return
        if (quantity == line.quantity) return
        if (quantity !in 1..minOf(CART_QUANTITY_LIMIT, line.available)) {
            _state.update { it.copy(notice = CartNotice.StockConflict) }
            return
        }
        mutate { repository.set(variantId, quantity) }
    }

    fun remove(variantId: String) = mutate { repository.remove(variantId) }

    fun applyCoupon() {
        if (!ownsCart(_state.value.owner)) return
        val code = formatCouponCode(_state.value.couponCode)
        when {
            customerSession.value == null -> setCouponError(CouponInputError.SIGN_IN)
            code == null -> setCouponError(CouponInputError.FORMAT)
            else -> mutateCoupon { repository.applyCoupon(code) }
        }
    }

    fun removeCoupon() {
        if (!ownsCart(_state.value.owner)) return
        if (customerSession.value == null) {
            setCouponError(CouponInputError.SIGN_IN)
            return
        }
        mutateCoupon { repository.removeCoupon() }
    }

    fun onCouponChange(value: String) {
        val owner = _state.value.owner
        if ((owner != null || nativeDraftEnabled) && ownsCart(owner) && value.length <= 64) {
            _state.update { it.copy(couponCode = value, couponInputError = null) }
        }
    }

    private fun setCouponError(error: CouponInputError) {
        _state.update { it.copy(couponInputError = error) }
    }

    private fun mutateCoupon(call: suspend () -> AppResult<CartOutcome>) {
        val owner = customerSession.value ?: return
        if (!ownsCart(owner)) return
        if (_state.value.isLoading || _state.value.isMutating) return
        _state.update { it.copy(isMutating = true, couponInputError = null, error = null, notice = null) }
        viewModelScope.launch {
            try {
                if (!ownsCart(owner)) return@launch
                val result = call()
                if (!ownsCart(owner)) return@launch
                when (result) {
                    is AppResult.Success -> applyOutcome(result.data)
                    is AppResult.Failure -> setCouponError(
                        when {
                            result.error.kind == AppErrorKind.UNAUTHORIZED -> CouponInputError.SIGN_IN
                            result.error.code?.startsWith("COUPON_") == true -> CouponInputError.REJECTED
                            else -> CouponInputError.UNAVAILABLE
                        },
                    )
                }
            } finally {
                if (ownsCart(owner)) _state.update { it.copy(isMutating = false) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    private fun mutate(call: suspend () -> AppResult<CartOutcome>) {
        val owner = customerSession.value
        val current = _state.value
        if (!ownsCart(owner) || current.isLoading || current.isMutating) return
        _state.update { it.copy(isMutating = true, error = null, notice = null) }
        viewModelScope.launch {
            try {
                if (!ownsCart(owner)) return@launch
                val result = call()
                if (!ownsCart(owner)) return@launch
                when (result) {
                    is AppResult.Success -> applyOutcome(result.data)
                    is AppResult.Failure -> _state.update { it.copy(error = result.error) }
                }
            } finally {
                if (ownsCart(owner)) _state.update { it.copy(isMutating = false) }
            }
        }
    }

    private fun applyOutcome(outcome: CartOutcome) {
        _state.update { state ->
            when (outcome) {
                is CartOutcome.Updated -> state.copy(
                    cart = outcome.cart,
                    couponCode = if (outcome.cart.promotion?.couponError != null) state.couponCode else outcome.cart.promotion?.couponCode.orEmpty(),
                    notice = when {
                        outcome.cart.promotion?.couponError != null -> CartNotice.CouponRejected
                        outcome.warnings.isNotEmpty() -> CartNotice.MergeWarnings(outcome.warnings)
                        else -> null
                    },
                )

                is CartOutcome.QuoteChanged -> state.copy(cart = outcome.cart, notice = CartNotice.QuoteChanged)
                is CartOutcome.StockConflict -> state.copy(
                    cart = outcome.cart ?: state.cart,
                    notice = CartNotice.StockConflict,
                )
            }
        }
    }
}
