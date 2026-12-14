package ir.iraniyaragh.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.PaymentOutcome
import ir.iraniyaragh.core.model.PaymentRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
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
    val owner: SessionIdentity? = null,
)

@HiltViewModel
class PaymentResultViewModel @Inject constructor(
    private val payments: PaymentRepository,
    sessions: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(PaymentResultUiState())
    val state: StateFlow<PaymentResultUiState> = _state.asStateFlow()
    val customer = sessions.sessionState
    private var requestVersion = 0L

    fun load(orderId: String) {
        val owner = customer.value
        val version = ++requestVersion
        fun current() = customer.value == owner && requestVersion == version
        if (owner == null) {
            _state.value = PaymentResultUiState(error = AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
            return
        }
        _state.value = PaymentResultUiState(isLoading = true, owner = owner)
        viewModelScope.launch {
            if (!current()) return@launch
            val initiation = payments.lastInitiation(orderId)
            if (!current()) return@launch
            when (initiation) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = initiation.error) }
                is AppResult.Success -> {
                    val payment = initiation.data
                    if (payment == null || payment.authority.isBlank()) {
                        _state.update {
                            it.copy(isLoading = false, error = AppError(AppErrorKind.NOT_FOUND, code = "PAYMENT_NOT_FOUND"))
                        }
                        return@launch
                    }
                    val result = payments.verify(payment.authority, null)
                    if (!current()) return@launch
                    when (result) {
                        is AppResult.Success -> _state.update {
                            if (result.data.matchesInitiation(orderId, payment.paymentId, payment.authority)) {
                                it.copy(outcome = result.data, isLoading = false)
                            } else it.copy(isLoading = false, error = AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION"))
                        }
                        is AppResult.Failure -> _state.update { it.copy(error = result.error, isLoading = false) }
                    }
                }
            }
        }
    }
}

private fun PaymentOutcome.matchesInitiation(expectedOrder: String, expectedPayment: String, expectedAuthority: String): Boolean {
    val proof = when (this) {
        is PaymentOutcome.Paid -> verification
        is PaymentOutcome.Replayed -> verification
        is PaymentOutcome.VerifiedAfterCancellation -> verification
        is PaymentOutcome.NotPaid -> verification
        is PaymentOutcome.Uncertain -> return (orderId == null || orderId == expectedOrder) &&
            (paymentId == null || paymentId == expectedPayment) && (authority == null || authority == expectedAuthority)
    }
    return proof.orderId == expectedOrder && proof.paymentId == expectedPayment && proof.authority == expectedAuthority
}
