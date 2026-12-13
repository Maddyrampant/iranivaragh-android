package ir.iraniyaragh.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.CheckoutRepository
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.PublicCommerceEstimateRepository
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val couponInputError: CouponInputError? = null,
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
) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState())
    val state: StateFlow<CartUiState> = _state.asStateFlow()
    val customerSession = sessionManager.sessionState
    suspend fun deliveryDestinations() = checkoutRepository.destinations()

    suspend fun estimateGuestShipping(
        lines: List<PublicEstimateRequest>,
        destination: DeliveryDestination,
    ): AppResult<BasketShippingEstimate> {
        val current = _state.value
        if (customerSession.value != null || current.isLoading || current.isMutating ||
            current.cart?.promotion?.couponCode != null || current.cart?.lines?.map {
                PublicEstimateRequest(it.variantId, it.quantity)
            } != lines
        ) return AppResult.Failure(AppError(AppErrorKind.VALIDATION))
        return publicEstimates.estimateShipping(lines, destination)
    }

    private var mergedGeneration: String? = null

    init {
        viewModelScope.launch {
            sessionManager.sessionState.collect { identity ->
                if (identity != null && mergedGeneration != identity.generation) {
                    mergedGeneration = identity.generation
                    syncAfterLogin()
                }
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.get()) {
                is AppResult.Success -> _state.update { it.copy(cart = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun add(variantId: String) = mutate { repository.add(variantId, 1) }

    fun setQuantity(variantId: String, quantity: Int) {
        val current = _state.value
        if (current.isLoading || current.isMutating) return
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
        val code = formatCouponCode(_state.value.couponCode)
        when {
            customerSession.value == null -> setCouponError(CouponInputError.SIGN_IN)
            code == null -> setCouponError(CouponInputError.FORMAT)
            else -> mutateCoupon { repository.applyCoupon(code) }
        }
    }

    fun removeCoupon() {
        if (customerSession.value == null) {
            setCouponError(CouponInputError.SIGN_IN)
            return
        }
        mutateCoupon { repository.removeCoupon() }
    }

    fun onCouponChange(value: String) {
        if (customerSession.value != null && value.length <= 64) {
            _state.update { it.copy(couponCode = value, couponInputError = null) }
        }
    }

    private fun setCouponError(error: CouponInputError) {
        _state.update { it.copy(couponInputError = error) }
    }

    private fun mutateCoupon(call: suspend () -> AppResult<CartOutcome>) {
        val generation = customerSession.value?.generation ?: return
        if (_state.value.isLoading || _state.value.isMutating) return
        _state.update { it.copy(isMutating = true, couponInputError = null, error = null, notice = null) }
        viewModelScope.launch {
            try {
                if (customerSession.value?.generation != generation) return@launch
                val result = call()
                if (customerSession.value?.generation != generation) return@launch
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
                _state.update { it.copy(isMutating = false) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    private fun syncAfterLogin() {
        viewModelScope.launch {
            when (val result = repository.syncAfterLogin()) {
                is AppResult.Success -> applyOutcome(result.data)
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    private fun mutate(call: suspend () -> AppResult<CartOutcome>) {
        viewModelScope.launch {
            _state.update { it.copy(isMutating = true, error = null, notice = null) }
            when (val result = call()) {
                is AppResult.Success -> applyOutcome(result.data)
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
            _state.update { it.copy(isMutating = false) }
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
