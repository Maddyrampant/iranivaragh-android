package ir.iraniyaragh.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.PaymentOutcome
import ir.iraniyaragh.core.model.PaymentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentResultUiState(
    val outcome: PaymentOutcome? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class PaymentResultViewModel @Inject constructor(
    private val payments: PaymentRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PaymentResultUiState())
    val state: StateFlow<PaymentResultUiState> = _state.asStateFlow()

    fun load(orderId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, outcome = null) }
            when (val initiation = payments.lastInitiation(orderId)) {
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoading = false, error = initiation.error) }
                    return@launch
                }

                is AppResult.Success -> {
                    val authority = initiation.data?.authority
                    if (authority.isNullOrBlank()) {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                error = AppError(AppErrorKind.NOT_FOUND, code = "PAYMENT_NOT_FOUND"),
                            )
                        }
                        return@launch
                    }
                    when (val result = payments.verify(authority, null)) {
                        is AppResult.Success -> _state.update { it.copy(outcome = result.data, isLoading = false) }
                        is AppResult.Failure -> _state.update { it.copy(error = result.error, isLoading = false) }
                    }
                }
            }
        }
    }
}
