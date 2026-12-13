package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.CommerceAlertPreferences
import ir.iraniyaragh.core.model.CommerceAlertsRepository
import ir.iraniyaragh.core.model.CommerceWatchKind
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommerceAlertsState(
    val identity: SessionIdentity? = null,
    val prefs: CommerceAlertPreferences? = null,
    val busy: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class CommerceAlertsViewModel @Inject constructor(
    private val repository: CommerceAlertsRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(CommerceAlertsState())
    val state = _state.asStateFlow()
    private var active: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { next ->
                if (_state.value.identity != next) {
                    active?.cancel()
                    _state.value = CommerceAlertsState(identity = next)
                    load()
                }
            }
        }
    }

    fun load() = request { repository.preferences() }

    fun toggleCart() {
        val prefs = _state.value.prefs ?: return
        if (!prefs.available.cart && !prefs.cart) return
        request { repository.setCart(!prefs.cart) }
    }

    fun toggleWatch(variantId: String, kind: CommerceWatchKind, outOfStock: Boolean) {
        val prefs = _state.value.prefs ?: return
        if (kind !in visibleWatchKinds(prefs, variantId, outOfStock)) return
        request { repository.setWatch(variantId, kind, !prefs.watches(variantId, kind)) }
    }

    private fun request(block: suspend () -> AppResult<CommerceAlertPreferences>) {
        val current = _state.value
        val session = identity.value ?: return
        if (current.identity != session || current.busy) return
        _state.update { it.copy(busy = true, error = null) }
        active = viewModelScope.launch {
            val result = block()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(prefs = result.data, busy = false)
                    is AppResult.Failure -> it.copy(error = result.error, busy = false)
                }
            }
        }
    }
}

internal fun visibleWatchKinds(prefs: CommerceAlertPreferences, variantId: String, outOfStock: Boolean): List<CommerceWatchKind> =
    buildList {
        if (prefs.watches(variantId, CommerceWatchKind.STOCK) || (outOfStock && prefs.available.stock)) add(CommerceWatchKind.STOCK)
        if (prefs.watches(variantId, CommerceWatchKind.PRICE) || prefs.available.price) add(CommerceWatchKind.PRICE)
    }

@Composable
fun ProductCommerceAlertControls(variantId: String, outOfStock: Boolean) {
    val viewModel: CommerceAlertsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    if (identity == null || state.identity != identity) return
    val prefs = state.prefs ?: return
    val kinds = visibleWatchKinds(prefs, variantId, outOfStock)
    if (kinds.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(designScale().spaceXs)) {
        kinds.forEach { kind ->
            val watched = prefs.watches(variantId, kind)
            val label = when (kind) {
                CommerceWatchKind.STOCK -> if (watched) R.string.alert_stock_remove else R.string.alert_stock_add
                CommerceWatchKind.PRICE -> if (watched) R.string.alert_price_remove else R.string.alert_price_add
            }
            OutlinedButton(
                onClick = { viewModel.toggleWatch(variantId, kind, outOfStock) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(label))
            }
        }
        if (state.error != null) AlertControlError(viewModel::load)
        Text(stringResource(R.string.alert_inbox_notice))
    }
}

@Composable
fun CartCommerceReminderControls() {
    val viewModel: CommerceAlertsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    if (identity == null || state.identity != identity) return
    val prefs = state.prefs ?: return
    if (!prefs.available.cart && !prefs.cart) return
    Column {
        OutlinedButton(
            onClick = viewModel::toggleCart, enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(if (prefs.cart) R.string.alert_cart_remove else R.string.alert_cart_add)) }
        if (state.error != null) AlertControlError(viewModel::load)
    }
}

@Composable
private fun AlertControlError(onReload: () -> Unit) {
    Text(stringResource(R.string.alert_update_error))
    TextButton(onClick = onReload) { Text(stringResource(R.string.alert_refresh)) }
}
