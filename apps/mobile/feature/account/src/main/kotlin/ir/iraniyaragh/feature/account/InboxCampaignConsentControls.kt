package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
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
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.CommerceAlertsRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxCampaignConsentState(
    val identity: SessionIdentity? = null,
    val enabled: Boolean? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
class InboxCampaignConsentViewModel @Inject constructor(
    private val repository: CommerceAlertsRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(InboxCampaignConsentState())
    val state = _state.asStateFlow()
    private var active: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { next ->
                if (_state.value.identity != next) {
                    active?.cancel()
                    _state.value = InboxCampaignConsentState(identity = next)
                    load()
                }
            }
        }
    }

    fun load() = request { repository.campaignConsent() }

    fun toggle() {
        val current = _state.value.enabled ?: return
        request { repository.setCampaignConsent(!current) }
    }

    private fun request(operation: suspend () -> AppResult<Boolean>) {
        val session = identity.value ?: return
        if (_state.value.identity != session || _state.value.busy) return
        _state.update { it.copy(busy = true, failed = false) }
        active = viewModelScope.launch {
            val result = operation()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(enabled = result.data, busy = false)
                    is AppResult.Failure -> it.copy(busy = false, failed = true)
                }
            }
        }
    }
}

@Composable
fun InboxCampaignConsentControls() {
    val viewModel: InboxCampaignConsentViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    if (identity == null || state.identity != identity) return
    InboxCampaignConsentSection(state, onToggle = viewModel::toggle, onReload = viewModel::load)
}

@Composable
fun InboxCampaignConsentSection(state: InboxCampaignConsentState, onToggle: () -> Unit, onReload: () -> Unit) {
    if (state.enabled == null && !state.failed) return
    Column(verticalArrangement = Arrangement.spacedBy(designScale().spaceXs)) {
        Text(stringResource(R.string.inbox_campaign_consent_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.inbox_campaign_consent_info), style = MaterialTheme.typography.bodySmall)
        state.enabled?.let { enabled ->
            OutlinedButton(
                onClick = onToggle, enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(if (enabled) R.string.inbox_campaign_opt_out else R.string.inbox_campaign_opt_in))
            }
        }
        if (state.failed) {
            Text(stringResource(R.string.inbox_campaign_consent_error))
            TextButton(onClick = onReload, enabled = !state.busy) { Text(stringResource(R.string.alert_refresh)) }
        }
    }
}
