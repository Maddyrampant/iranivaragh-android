package ir.iraniyaragh.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CustomerTradeRepository
import ir.iraniyaragh.core.model.CustomerTradeStatus
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.TradeQuickLine
import ir.iraniyaragh.core.model.TradeQuickOrderRepository
import ir.iraniyaragh.core.model.TradeQuickPreview
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickTradeDraft(val id: Int, val sku: String = "", val quantity: String = "۱")

data class TradeQuickUiState(
    val identity: SessionIdentity? = null,
    val approved: Boolean = false,
    val loaded: Boolean = false,
    val busy: Boolean = false,
    val drafts: List<QuickTradeDraft> = listOf(QuickTradeDraft(0)),
    val preview: TradeQuickPreview? = null,
    val error: AppError? = null,
    val ambiguousAdd: Boolean = false,
    val added: Boolean = false,
) {
    val canEdit get() = approved && !busy && !ambiguousAdd && !added
}

@HiltViewModel
class TradeQuickOrderViewModel @Inject constructor(
    private val trade: CustomerTradeRepository,
    private val quick: TradeQuickOrderRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(TradeQuickUiState())
    val state = _state.asStateFlow()
    private var active: Job? = null
    private var nextRow = 1

    init {
        viewModelScope.launch {
            identity.collect { next ->
                if (_state.value.identity != next) {
                    active?.cancel()
                    _state.value = TradeQuickUiState(identity = next)
                    nextRow = 1
                    loadTrade()
                }
            }
        }
    }

    fun loadTrade() {
        val session = identity.value ?: return
        if (_state.value.identity != session || _state.value.busy || _state.value.ambiguousAdd) return
        _state.update { it.copy(busy = true, error = null, approved = false, preview = null) }
        active = viewModelScope.launch {
            val result = trade.account()
            if (identity.value != session) return@launch
            _state.update { old ->
                when (result) {
                    is AppResult.Success -> old.copy(busy = false, loaded = true, approved = result.data.trade?.status == CustomerTradeStatus.APPROVED)
                    is AppResult.Failure -> old.copy(busy = false, loaded = false, error = result.error)
                }
            }
        }
    }

    fun addRow() {
        if (_state.value.canEdit && _state.value.drafts.size < 100) edit { it + QuickTradeDraft(nextRow++) }
    }

    fun removeRow(id: Int) = edit { rows -> if (rows.size > 1) rows.filterNot { it.id == id } else rows }
    fun onSku(id: Int, sku: String) {
        if (sku.length <= 120) edit { rows -> rows.map { if (it.id == id) it.copy(sku = sku) else it } }
    }
    fun onQuantity(id: Int, quantity: String) {
        if (quantity.length <= 6) edit { rows -> rows.map { if (it.id == id) it.copy(quantity = quantity) else it } }
    }

    fun preview() {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || !current.canEdit) return
        val lines = current.drafts.map {
            val quantity = tradeQuantity(it.quantity)
            if (quantity == null || it.sku.isBlank()) {
                _state.update { old -> old.copy(error = invalidInput(), preview = null) }
                return
            }
            TradeQuickLine(it.sku, quantity)
        }
        _state.update { it.copy(busy = true, preview = null, error = null) }
        active = viewModelScope.launch {
            val result = quick.preview(lines)
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(busy = false, preview = result.data)
                    is AppResult.Failure -> it.copy(busy = false, error = result.error)
                }
            }
        }
    }

    fun add() {
        val session = identity.value ?: return
        val current = _state.value
        val quote = current.preview?.takeIf(TradeQuickPreview::canAdd) ?: return
        if (current.identity != session || !current.approved || current.busy || current.added) return
        _state.update { it.copy(busy = true, error = null) }
        active = viewModelScope.launch {
            val result = quick.add(quote)
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(busy = false, preview = null, ambiguousAdd = false, added = true)
                    is AppResult.Failure -> {
                        val uncertain = result.error.kind in setOf(
                            AppErrorKind.OFFLINE, AppErrorKind.TIMEOUT, AppErrorKind.UNKNOWN,
                            AppErrorKind.API, AppErrorKind.RATE_LIMITED, AppErrorKind.UNAUTHORIZED,
                        )
                        it.copy(
                            busy = false,
                            ambiguousAdd = uncertain || result.error.code == "TRADE_REVIEW_PENDING",
                            preview = if (uncertain) quote else null,
                            error = result.error,
                        )
                    }
                }
            }
        }
    }

    private fun edit(change: (List<QuickTradeDraft>) -> List<QuickTradeDraft>) {
        _state.update { if (!it.canEdit) it else it.copy(drafts = change(it.drafts), preview = null, error = null) }
    }

    private fun invalidInput() = AppError(AppErrorKind.VALIDATION, code = "INVALID_TRADE_QUICK_INPUT")
}

internal fun tradeQuantity(raw: String): Int? {
    val digits = raw.trim().map {
        when (it) {
            in '۰'..'۹' -> '0' + (it - '۰')
            in '٠'..'٩' -> '0' + (it - '٠')
            else -> it
        }
    }.joinToString("")
    return digits.takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()?.takeIf { it in 1..999_999 }
}
