package ir.iraniyaragh.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartReorderRepository
import ir.iraniyaragh.core.model.OrderDetail
import ir.iraniyaragh.core.model.OrderRepository
import ir.iraniyaragh.core.model.PaymentHandoffLauncher
import ir.iraniyaragh.core.model.PaymentInitiation
import ir.iraniyaragh.core.model.PaymentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrderDetailUiState(
    val detail: OrderDetail? = null,
    val initiation: PaymentInitiation? = null,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val error: AppError? = null,
    val actionError: AppError? = null,
    val cancelled: Boolean = false,
    val isReordering: Boolean = false,
    val reorderConfirmed: Boolean = false,
    val reorderError: AppError? = null,
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val orders: OrderRepository,
    private val payments: PaymentRepository,
    private val handoff: PaymentHandoffLauncher,
    private val reorders: CartReorderRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()
    private var orderId: String? = null

    fun load(orderId: String) {
        if (this.orderId != orderId) {
            _state.value = OrderDetailUiState(isLoading = true)
            this.orderId = orderId
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val result = orders.detail(orderId)
            if (this@OrderDetailViewModel.orderId != orderId) return@launch
            when (result) {
                is AppResult.Success -> _state.update { it.copy(detail = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun pay() {
        val id = orderId ?: return
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, actionError = null) }
            when (val result = payments.initiate(id)) {
                is AppResult.Success -> when (val launched = handoff.launch(result.data.redirectUrl)) {
                    is AppResult.Success -> _state.update { it.copy(initiation = result.data, isActing = false) }
                    is AppResult.Failure -> _state.update { it.copy(actionError = launched.error, isActing = false) }
                }

                is AppResult.Failure -> _state.update { it.copy(actionError = result.error, isActing = false) }
            }
        }
    }

    fun cancel() {
        val id = orderId ?: return
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, actionError = null) }
            when (val result = orders.cancel(id)) {
                is AppResult.Success -> {
                    load(id)
                    _state.update { it.copy(isActing = false, cancelled = true) }
                }

                is AppResult.Failure -> _state.update { it.copy(actionError = result.error, isActing = false) }
            }
        }
    }

    fun reorder() {
        val id = orderId ?: return
        val current = _state.value
        if (current.isLoading || current.isActing || current.isReordering || current.reorderConfirmed ||
            current.detail?.id != id || !isEligibleForReorder(current.detail)
        ) return
        _state.update { it.copy(isReordering = true, reorderError = null) }
        viewModelScope.launch {
            val result = reorders.reorder(id)
            if (id != orderId) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(isReordering = false, reorderConfirmed = true)
                    is AppResult.Failure -> it.copy(isReordering = false, reorderError = result.error)
                }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null, actionError = null) }
    }
}

internal fun isEligibleForReorder(order: OrderDetail?): Boolean =
    order != null && isCompleteRepeatPurchase(order.status, order.items.size, order.itemCount)

internal fun isCompleteRepeatPurchase(status: String, displayedCount: Int, expectedCount: Int): Boolean =
    status in setOf("PAID", "CREDIT_APPROVED", "RETURNED") &&
        displayedCount in 1..100 && displayedCount == expectedCount
