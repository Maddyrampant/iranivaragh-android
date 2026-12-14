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
import ir.iraniyaragh.core.model.InvoicePdfArtifact
import ir.iraniyaragh.core.model.InvoicePdfView
import ir.iraniyaragh.core.model.InvoiceRepository
import ir.iraniyaragh.core.model.InvoiceSummary
import ir.iraniyaragh.core.model.NotificationPage
import ir.iraniyaragh.core.model.NotificationRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.model.SupportRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val identity: SessionIdentity? = null,
    val page: NotificationPage? = null,
    val unreadCount: Int = 0,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()
    private var active: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { next ->
                if (_state.value.identity != next) {
                    active?.cancel()
                    _state.value = NotificationsUiState(identity = next)
                    load()
                }
            }
        }
    }

    fun load() = requestPage(null)

    fun loadMore() {
        val cursor = _state.value.page?.nextCursor?.takeIf { it.isNotBlank() } ?: return
        requestPage(cursor)
    }

    private fun requestPage(cursor: String?) {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || current.isLoading || current.isActing) return
        _state.update { it.copy(isLoading = true, error = null) }
        active = viewModelScope.launch {
            val result = repository.list(cursor)
            if (identity.value != session) return@launch
            _state.update { ui ->
                when (result) {
                    is AppResult.Success -> {
                        val page = mergeNotificationPage(if (cursor == null) null else ui.page, result.data, cursor)
                        ui.copy(page = page, unreadCount = page.unreadCount, isLoading = false)
                    }
                    is AppResult.Failure -> ui.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun markAllRead() = mutate { session ->
        when (val result = repository.markAllRead()) {
            is AppResult.Success -> if (identity.value == session) {
                _state.update {
                    it.copy(
                        page = it.page?.let { page -> page.copy(items = page.items.map { row -> row.copy(read = true) }) },
                        unreadCount = result.data,
                    )
                }
            }
            is AppResult.Failure -> setError(session, result.error)
        }
    }

    fun setRead(id: String, read: Boolean) {
        if (_state.value.page?.items?.any { it.id == id && it.read != read } != true) return
        mutate { session ->
            val result = repository.setRead(id, read)
            if (identity.value != session) return@mutate
            when (result) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(page = it.page?.let { page ->
                            page.copy(items = page.items.map { row -> if (row.id == id) result.data else row })
                        })
                    }
                    val counted = repository.unreadCount()
                    if (identity.value == session && counted is AppResult.Success) {
                        _state.update { it.copy(unreadCount = counted.data) }
                    }
                }
                is AppResult.Failure -> setError(session, result.error)
            }
        }
    }

    private fun setError(session: SessionIdentity, error: AppError) {
        if (identity.value == session) _state.update { it.copy(error = error) }
    }

    private fun mutate(block: suspend (SessionIdentity) -> Unit) {
        val session = identity.value ?: return
        val ui = _state.value
        if (ui.identity != session || ui.isActing || ui.isLoading) return
        _state.update { it.copy(isActing = true, error = null) }
        active = viewModelScope.launch {
            try {
                block(session)
            } finally {
                if (identity.value == session) _state.update { it.copy(isActing = false) }
            }
        }
    }
}

internal fun mergeNotificationPage(
    previous: NotificationPage?,
    received: NotificationPage,
    requestedCursor: String?,
): NotificationPage {
    val existing = previous?.items.orEmpty()
    val merged = (existing + received.items).associateBy { it.id }.values.toList()
    val addsItems = merged.size > existing.map { it.id }.distinct().size
    val advance = received.nextCursor?.takeIf { it.isNotBlank() && it != requestedCursor && it.length <= 2048 &&
        (requestedCursor == null || addsItems) }
    return received.copy(items = merged, nextCursor = advance)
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
    val pdfArtifact: InvoicePdfArtifact? = null,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val isDownloadingPdf: Boolean = false,
    val pdfMessage: Int? = null,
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
            _state.update { it.copy(isActing = true, error = null, pdfMessage = null) }
            when (val result = repository.requestPdf(id)) {
                is AppResult.Success -> _state.update { it.copy(pdf = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun refreshPdf(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, pdfMessage = null) }
            when (val result = repository.pdfStatus(id)) {
                is AppResult.Success -> _state.update { it.copy(pdf = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun downloadPdf(id: String, fallbackNumber: String) {
        viewModelScope.launch {
            _state.update { it.copy(isDownloadingPdf = true, error = null, pdfMessage = null, pdfArtifact = null) }
            when (val result = repository.downloadPdf(id, fallbackNumber)) {
                is AppResult.Success -> _state.update {
                    it.copy(pdfArtifact = result.data, isDownloadingPdf = false, pdfMessage = ir.iraniyaragh.feature.account.R.string.invoices_pdf_ready)
                }
                is AppResult.Failure -> _state.update { it.copy(isDownloadingPdf = false, error = result.error) }
            }
        }
    }

    fun requestAndDownloadPdf(id: String, fallbackNumber: String) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, isDownloadingPdf = true, error = null, pdfMessage = ir.iraniyaragh.feature.account.R.string.invoices_pdf_preparing, pdfArtifact = null) }
            when (val request = repository.requestPdf(id)) {
                is AppResult.Failure -> {
                    _state.update { it.copy(isActing = false, isDownloadingPdf = false, error = request.error) }
                    return@launch
                }
                is AppResult.Success -> _state.update { it.copy(pdf = request.data) }
            }

            var ready = _state.value.pdf?.status == "READY"
            repeat(PDF_POLL_ATTEMPTS) {
                if (ready) return@repeat
                kotlinx.coroutines.delay(PDF_POLL_INTERVAL_MS)
                when (val status = repository.pdfStatus(id)) {
                    is AppResult.Success -> {
                        _state.update { it.copy(pdf = status.data) }
                        ready = status.data.status == "READY"
                    }
                    is AppResult.Failure -> {
                        _state.update { it.copy(isActing = false, isDownloadingPdf = false, error = status.error) }
                        return@launch
                    }
                }
            }

            if (!ready) {
                _state.update { it.copy(isActing = false, isDownloadingPdf = false, pdfMessage = ir.iraniyaragh.feature.account.R.string.invoices_pdf_not_ready) }
                return@launch
            }

            when (val result = repository.downloadPdf(id, fallbackNumber)) {
                is AppResult.Success -> _state.update {
                    it.copy(pdfArtifact = result.data, isActing = false, isDownloadingPdf = false, pdfMessage = ir.iraniyaragh.feature.account.R.string.invoices_pdf_ready)
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, isDownloadingPdf = false, error = result.error) }
            }
        }
    }

    fun consumePdfArtifact() {
        _state.update { it.copy(pdfArtifact = null) }
    }

    fun dismissError() {
        _state.update { it.copy(error = null, pdfMessage = null) }
    }
}

private const val PDF_POLL_ATTEMPTS = 45
private const val PDF_POLL_INTERVAL_MS = 2_000L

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
