package ir.iraniyaragh.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AuthRepository
import ir.iraniyaragh.core.model.CustomerSession
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SessionsUiState(
    val sessions: List<CustomerSession> = emptyList(),
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val currentSessionRevoked: Boolean = false,
)

@HiltViewModel
class SessionsViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(SessionsUiState())
    val state: StateFlow<SessionsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.sessions()) {
                is AppResult.Success -> _state.update {
                    it.copy(sessions = result.data, isLoading = false, currentSessionRevoked = false)
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun revoke(session: CustomerSession) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.deleteSession(session.sessionId)) {
                is AppResult.Success -> {
                    if (session.current) sessionManager.forgetCurrentSession()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            currentSessionRevoked = session.current,
                            sessions = if (session.current) emptyList() else it.sessions.filter { item ->
                                item.sessionId != session.sessionId
                            },
                        )
                    }
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}
