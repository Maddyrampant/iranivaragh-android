package ir.iraniyaragh.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CreditRepository
import ir.iraniyaragh.core.model.CreditStatementView
import ir.iraniyaragh.core.model.CreditReturnView
import ir.iraniyaragh.core.model.InvoiceDetail
import ir.iraniyaragh.core.model.InvoicePdfView
import ir.iraniyaragh.core.model.InvoiceRepository
import ir.iraniyaragh.core.model.InvoiceSummary
import ir.iraniyaragh.core.model.NotificationPage
import ir.iraniyaragh.core.model.NotificationRepository
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.model.SupportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val page: NotificationPage? = null,
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(cursor: String? = null, unreadOnly: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.list(cursor, unreadOnly)) {
                is AppResult.Success -> _state.update {
                    it.copy(page = result.data, unreadCount = result.data.unreadCount, isLoading = false)
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null) }
            when (val result = repository.markAllRead()) {
                is AppResult.Success -> {
                    _state.update { it.copy(unreadCount = result.data, isActing = false) }
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun setRead(id: String, read: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null) }
            when (val result = repository.setRead(id, read)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isActing = false) }
                    load()
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}

data class CreditUiState(
    val statement: CreditStatementView? = null,
    val returns: List<CreditReturnView> = emptyList(),
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class CreditViewModel @Inject constructor(
    private val repository: CreditRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CreditUiState())
    val state: StateFlow<CreditUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.statement()) {
                is AppResult.Success -> _state.update { it.copy(statement = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun loadReturns(orderId: String) {
        viewModelScope.launch {
            when (val result = repository.returns(orderId)) {
                is AppResult.Success -> _state.update { it.copy(returns = result.data) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}

data class InvoicesUiState(
    val items: List<InvoiceSummary> = emptyList(),
    val detail: InvoiceDetail? = null,
    val pdf: InvoicePdfView? = null,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class InvoicesViewModel @Inject constructor(
    private val repository: InvoiceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(InvoicesUiState())
    val state: StateFlow<InvoicesUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.list()) {
                is AppResult.Success -> _state.update { it.copy(items = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun loadDetail(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.detail(id)) {
                is AppResult.Success -> _state.update { it.copy(detail = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun requestPdf(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null) }
            when (val result = repository.requestPdf(id)) {
                is AppResult.Success -> _state.update { it.copy(pdf = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun refreshPdf(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null) }
            when (val result = repository.pdfStatus(id)) {
                is AppResult.Success -> _state.update { it.copy(pdf = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}

data class SupportUiState(
    val config: SupportConfig? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val repository: SupportRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.config()) {
                is AppResult.Success -> _state.update { it.copy(config = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}
