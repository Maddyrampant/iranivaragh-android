package ir.iraniyaragh.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.LoyaltyAccount
import ir.iraniyaragh.core.model.LoyaltyRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoyaltyState(
    val identity: SessionIdentity? = null,
    val account: LoyaltyAccount? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val error: AppError? = null,
    val actionError: AppError? = null,
    val referralInput: String = "",
)

@HiltViewModel
class LoyaltyViewModel @Inject constructor(
    private val repository: LoyaltyRepository,
    private val sessions: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(LoyaltyState())
    val state = _state.asStateFlow()
    val identity = sessions.sessionState
    private var request: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { newIdentity ->
                if (_state.value.identity != newIdentity) {
                    request?.cancel()
                    _state.value = LoyaltyState(identity = newIdentity)
                    reload()
                }
            }
        }
    }

    fun reload() {
        val session = identity.value ?: return
        if (_state.value.identity != session || _state.value.busy || _state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        request = viewModelScope.launch {
            val result = repository.account()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(account = result.data, loading = false)
                    is AppResult.Failure -> it.copy(error = result.error, loading = false)
                }
            }
        }
    }

    fun onReferralInput(code: String) {
        if (code.length <= 40) _state.update { it.copy(referralInput = code, actionError = null) }
    }

    fun createInvite() {
        val account = _state.value.account ?: return
        if (account.referralBonus == null || account.inviteCode != null) return
        mutate({ repository.createInvite() }) { data, code -> data.copy(inviteCode = code) }
    }

    fun registerReferral() {
        val current = _state.value
        val account = current.account ?: return
        if (account.referralBonus == null || account.referralRegistered || current.referralInput.isBlank()) return
        mutate({ repository.registerReferral(current.referralInput) }) { data, _ -> data.copy(referralRegistered = true) }
    }

    private fun <T> mutate(call: suspend () -> AppResult<T>, update: (LoyaltyAccount, T) -> LoyaltyAccount) {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || current.busy || current.loading || current.account == null) return
        _state.update { it.copy(busy = true, actionError = null) }
        request = viewModelScope.launch {
            val result = call()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(account = update(current.account, result.data), busy = false)
                    is AppResult.Failure -> it.copy(actionError = result.error, busy = false)
                }
            }
        }
    }
}
