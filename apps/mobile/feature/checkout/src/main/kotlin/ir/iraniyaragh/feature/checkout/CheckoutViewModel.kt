package ir.iraniyaragh.feature.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CheckoutAddress
import ir.iraniyaragh.core.model.CheckoutOutcome
import ir.iraniyaragh.core.model.CheckoutPreview
import ir.iraniyaragh.core.model.CheckoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AddressField { PROVINCE, CITY, ADDRESS, POSTAL_CODE, RECIPIENT, MOBILE }

data class CheckoutUiState(
    val provinceCode: String = "",
    val city: String = "",
    val address: String = "",
    val postalCode: String = "",
    val recipient: String = "",
    val mobile: String = "",
    val preview: CheckoutPreview? = null,
    val selectedQuoteId: String? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
    val quoteChanged: Boolean = false,
    val stockConflict: Boolean = false,
    val createdOrderId: String? = null,
)

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val repository: CheckoutRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()
    private var lastAction: Action = Action.PREVIEW

    private enum class Action { PREVIEW, PLACE_ORDER }

    fun retry() {
        when (lastAction) {
            Action.PREVIEW -> preview()
            Action.PLACE_ORDER -> placeOrder()
        }
    }

    fun onAddressChange(field: AddressField, value: String) {
        lastAction = Action.PREVIEW
        _state.update { current ->
            val updated = when (field) {
                AddressField.PROVINCE -> current.copy(provinceCode = value)
                AddressField.CITY -> current.copy(city = value)
                AddressField.ADDRESS -> current.copy(address = value)
                AddressField.POSTAL_CODE -> current.copy(postalCode = value)
                AddressField.RECIPIENT -> current.copy(recipient = value)
                AddressField.MOBILE -> current.copy(mobile = value)
            }
            updated.copy(preview = null, selectedQuoteId = null, quoteChanged = false, stockConflict = false)
        }
    }

    fun preview() {
        lastAction = Action.PREVIEW
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.preview(itAddress())) {
                is AppResult.Success -> _state.update { current ->
                    current.copy(
                        preview = result.data,
                        selectedQuoteId = result.data.shipping.firstOrNull()?.quoteId,
                        isLoading = false,
                        quoteChanged = false,
                    )
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun selectQuote(quoteId: String) {
        _state.update { it.copy(selectedQuoteId = quoteId) }
    }

    fun placeOrder() {
        lastAction = Action.PLACE_ORDER
        val quoteId = _state.value.selectedQuoteId
        if (quoteId == null) {
            _state.update { it.copy(error = AppError(AppErrorKind.VALIDATION, code = "SHIPPING_QUOTE_REQUIRED")) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, error = null, quoteChanged = false, stockConflict = false) }
            when (val result = repository.create(itAddress(), quoteId)) {
                is AppResult.Success -> when (val outcome = result.data) {
                    is CheckoutOutcome.Created -> _state.update {
                        it.copy(isSubmitting = false, createdOrderId = outcome.order.id)
                    }

                    is CheckoutOutcome.QuoteChanged -> {
                        _state.update {
                            it.copy(
                                isSubmitting = false,
                                quoteChanged = true,
                                preview = null,
                                selectedQuoteId = null,
                            )
                        }
                        preview()
                    }

                    is CheckoutOutcome.StockConflict -> _state.update { it.copy(isSubmitting = false, stockConflict = true) }
                }

                is AppResult.Failure -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }

    fun consumeCreatedOrder() {
        _state.update { it.copy(createdOrderId = null) }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private fun itAddress(): CheckoutAddress = _state.value.let { state ->
        CheckoutAddress(
            provinceCode = state.provinceCode.trim(),
            city = state.city.trim(),
            address = state.address.trim(),
            postalCode = state.postalCode.trim(),
            recipient = state.recipient.trim(),
            mobile = state.mobile.trim(),
        )
    }
}
