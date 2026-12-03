package ir.iraniyaragh.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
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
)

@HiltViewModel
class CartViewModel @Inject constructor(
    private val repository: CartRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState())
    val state: StateFlow<CartUiState> = _state.asStateFlow()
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

    fun setQuantity(variantId: String, quantity: Int) = mutate { repository.set(variantId, quantity) }

    fun remove(variantId: String) = mutate { repository.remove(variantId) }

    fun applyCoupon() {
        val code = _state.value.couponCode
        mutate { repository.applyCoupon(code) }
    }

    fun removeCoupon() = mutate { repository.removeCoupon() }

    fun onCouponChange(value: String) {
        _state.update { it.copy(couponCode = value) }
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
                    couponCode = outcome.cart.promotion?.couponCode.orEmpty(),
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
