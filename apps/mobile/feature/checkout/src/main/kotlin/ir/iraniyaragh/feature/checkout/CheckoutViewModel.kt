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
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.DeliveryGeography
import ir.iraniyaragh.core.model.checkoutDisplayQuote
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AddressField { ADDRESS, POSTAL_CODE, RECIPIENT, MOBILE }

data class CheckoutUiState(
    val geography: DeliveryGeography? = null,
    val provinceId: String? = null,
    val cityId: String? = null,
    val destinationsLoading: Boolean = false,
    val destinationsError: AppError? = null,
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
) {
    val province get() = geography?.provinces?.find { it.id == provinceId }
    val city get() = province?.cities?.find { it.id == cityId }
    val destination get() = geography?.let { current ->
        province?.let { selectedProvince ->
            city?.let { selectedCity -> DeliveryDestination(current.version, selectedProvince.id, selectedCity.id) }
        }
    }
}

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val repository: CheckoutRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()
    private var lastAction: Action = Action.PREVIEW

    private enum class Action { PREVIEW, PLACE_ORDER }

    init { loadDestinations() }

    fun loadDestinations() {
        if (_state.value.destinationsLoading || _state.value.isSubmitting) return
        _state.update { it.copy(destinationsLoading = true, destinationsError = null) }
        viewModelScope.launch {
            when (val result = repository.destinations()) {
                is AppResult.Success -> _state.update { current ->
                    val validProvince = result.data.provinces.find { it.id == current.provinceId }
                    val validCity = validProvince?.cities?.find { it.id == current.cityId }
                    current.copy(
                        geography = result.data,
                        provinceId = validProvince?.id,
                        cityId = validCity?.id,
                        destinationsLoading = false,
                        preview = null,
                        selectedQuoteId = null,
                    )
                }
                is AppResult.Failure -> _state.update {
                    it.copy(destinationsLoading = false, destinationsError = result.error, geography = null,
                        provinceId = null, cityId = null, preview = null, selectedQuoteId = null)
                }
            }
        }
    }

    fun selectProvince(id: String) {
        _state.update { current ->
            if (current.isSubmitting || current.isLoading || current.destinationsLoading ||
                current.provinceId == id || current.geography?.provinces?.none { it.id == id } != false) return@update current
            current.copy(provinceId = id, cityId = null, preview = null, selectedQuoteId = null, error = null, quoteChanged = false)
        }
    }

    fun selectCity(id: String) {
        _state.update { current ->
            if (current.isSubmitting || current.isLoading || current.destinationsLoading ||
                current.cityId == id || current.province?.cities?.none { it.id == id } != false) return@update current
            current.copy(cityId = id, preview = null, selectedQuoteId = null, error = null, quoteChanged = false)
        }
    }

    fun retry() {
        when (lastAction) {
            Action.PREVIEW -> preview()
            Action.PLACE_ORDER -> placeOrder()
        }
    }

    fun onAddressChange(field: AddressField, value: String) {
        if (_state.value.isLoading || _state.value.isSubmitting) return
        lastAction = Action.PREVIEW
        _state.update { current ->
            val updated = when (field) {
                AddressField.ADDRESS -> current.copy(address = value)
                AddressField.POSTAL_CODE -> current.copy(postalCode = value)
                AddressField.RECIPIENT -> current.copy(recipient = value)
                AddressField.MOBILE -> current.copy(mobile = value)
            }
            updated.copy(preview = null, selectedQuoteId = null, quoteChanged = false, stockConflict = false)
        }
    }

    fun preview() {
        val current = _state.value
        val address = current.toAddress() ?: return
        if (current.isLoading || current.isSubmitting || current.destinationsLoading) return
        lastAction = Action.PREVIEW
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.preview(address)) {
                is AppResult.Success -> _state.update { current ->
                    current.copy(
                        preview = result.data,
                        selectedQuoteId = result.data.shipping.firstOrNull {
                            checkoutDisplayQuote(result.data.cart, it, Instant.now()) != null
                        }?.quoteId,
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
        val current = _state.value
        val address = current.toAddress() ?: return
        if (current.isLoading || current.isSubmitting || current.destinationsLoading) return
        val quoteId = current.selectedQuoteId
        if (quoteId == null) {
            _state.update { it.copy(error = AppError(AppErrorKind.VALIDATION, code = "SHIPPING_QUOTE_REQUIRED")) }
            return
        }
        val previewState = current.preview
        val quote = previewState?.shipping?.find { it.quoteId == quoteId }
        if (previewState == null || quote == null || checkoutDisplayQuote(previewState.cart, quote, Instant.now()) == null) {
            _state.update { it.copy(preview = null, selectedQuoteId = null, quoteChanged = true) }
            preview()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, error = null, quoteChanged = false, stockConflict = false) }
            when (val result = repository.create(address, quoteId)) {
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
                        // A stale quote may refer to an older destination version.
                        // Reload the server list, then let the customer request a fresh quote.
                        loadDestinations()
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

    private fun CheckoutUiState.toAddress(): CheckoutAddress? {
        val selectedProvince = province ?: return null
        val selectedCity = city ?: return null
        val selectedDestination = destination ?: return null
        return CheckoutAddress(
            provinceCode = selectedProvince.code,
            city = selectedCity.name,
            address = address.trim(),
            postalCode = postalCode.trim(),
            recipient = recipient.trim(),
            mobile = mobile.trim(),
            destination = selectedDestination,
        )
    }
}
