package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.CustomerTradeRepository
import ir.iraniyaragh.core.model.CustomerTradeStatus
import ir.iraniyaragh.core.model.CustomerTradeView
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TradeUiState(
    val identity: SessionIdentity? = null,
    val view: CustomerTradeView? = null,
    val loading: Boolean = false,
    val applying: Boolean = false,
    val error: AppError? = null,
    val name: String = "",
) {
    val canApply: Boolean get() = view != null && view.trade?.status !in
        setOf(CustomerTradeStatus.APPROVED, CustomerTradeStatus.PENDING)
}

@HiltViewModel
class CustomerTradeViewModel @Inject constructor(
    private val repository: CustomerTradeRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(TradeUiState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { next ->
                if (_state.value.identity != next) {
                    request?.cancel()
                    _state.value = TradeUiState(identity = next)
                    load()
                }
            }
        }
    }

    fun load() {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || current.applying || current.loading) return
        _state.update { it.copy(loading = true, error = null) }
        request = viewModelScope.launch {
            val result = repository.account()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(view = result.data, loading = false)
                    is AppResult.Failure -> it.copy(error = result.error, loading = false)
                }
            }
        }
    }

    fun onName(name: String) {
        if (name.length <= 120) _state.update { it.copy(name = name) }
    }

    fun apply() {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || !current.canApply || current.loading || current.applying || current.name.isBlank()) return
        _state.update { it.copy(applying = true, error = null) }
        request = viewModelScope.launch {
            val result = repository.apply(current.name, current.view?.trade?.version ?: 0)
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(view = CustomerTradeView(result.data), applying = false, name = "")
                    is AppResult.Failure -> it.copy(error = result.error, applying = false)
                }
            }
        }
    }
}

@Composable
fun CustomerTradeRoute(onSignIn: () -> Unit, onQuickOrder: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: CustomerTradeViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    val visible = if (state.identity == identity) state else TradeUiState(identity = identity, loading = identity != null)
    val scale = designScale()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.trade_title), style = MaterialTheme.typography.headlineMedium)
        if (visible.identity == null) {
            Text(stringResource(R.string.trade_sign_in_required))
            Button(onClick = onSignIn) { Text(stringResource(R.string.loyalty_sign_in)) }
        } else {
            if (visible.loading || visible.applying) LoadingRow()
            visible.error?.let { error ->
                ErrorRow(errorLabel(error, stringResource(R.string.trade_error)), viewModel::load)
            }
            visible.view?.let { snapshot ->
                val account = snapshot.trade
                if (account == null) {
                    Text(stringResource(R.string.trade_none))
                } else {
                    val status = when (account.status) {
                        CustomerTradeStatus.PENDING -> R.string.trade_pending
                        CustomerTradeStatus.APPROVED -> R.string.trade_approved
                        CustomerTradeStatus.REJECTED -> R.string.trade_rejected
                        CustomerTradeStatus.REVOKED -> R.string.trade_revoked
                    }
                    Text(account.businessName, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(status))
                    if (account.status == CustomerTradeStatus.APPROVED) {
                        Button(onClick = onQuickOrder, enabled = !visible.loading && !visible.applying) {
                            Text(stringResource(R.string.trade_quick_title))
                        }
                    }
                }
                if (visible.canApply) {
                    OutlinedTextField(
                        value = visible.name, onValueChange = viewModel::onName, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, enabled = !visible.loading && !visible.applying,
                        label = { Text(stringResource(R.string.trade_business_name)) },
                    )
                    Button(
                        onClick = viewModel::apply,
                        enabled = !visible.loading && !visible.applying && visible.name.isNotBlank() &&
                            visible.error?.code != "STALE_VERSION",
                    ) { Text(stringResource(R.string.trade_apply)) }
                } else {
                    OutlinedButton(onClick = viewModel::load, enabled = !visible.loading && !visible.applying) {
                        Text(stringResource(R.string.trade_reload))
                    }
                }
            }
        }
    }
}
