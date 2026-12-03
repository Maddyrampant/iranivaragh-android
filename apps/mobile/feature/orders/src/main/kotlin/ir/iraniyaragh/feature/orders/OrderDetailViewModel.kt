package ir.iraniyaragh.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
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
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val orders: OrderRepository,
    private val payments: PaymentRepository,
    private val handoff: PaymentHandoffLauncher,
) : ViewModel() {
    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()
    private var orderId: String? = null

    fun load(orderId: String) {
        this.orderId = orderId
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = orders.detail(orderId)) {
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

    fun dismissError() {
        _state.update { it.copy(error = null, actionError = null) }
    }
}
