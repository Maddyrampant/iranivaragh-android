package ir.iraniyaragh.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AddressDraft
import ir.iraniyaragh.core.model.CustomerAccount
import ir.iraniyaragh.core.model.CustomerProfileRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProfileUiState(
    val account: CustomerAccount? = null,
    val identity: SessionIdentity? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val needsInitialization: Boolean = false,
    val saved: Boolean = false,
    val signedOut: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: CustomerProfileRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()
    private var profileIdempotencyKey = UUID.randomUUID().toString()
    private var addressIdempotencyKey = UUID.randomUUID().toString()

    init {
        viewModelScope.launch {
            sessionManager.sessionState.collect { identity ->
                _state.update { it.copy(identity = identity) }
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, saved = false) }
            when (val result = repository.get()) {
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, account = result.data, needsInitialization = false)
                }

                is AppResult.Failure -> _state.update {
                    it.copy(
                        isLoading = false,
                        error = result.error,
                        needsInitialization = result.error.kind == AppErrorKind.NOT_FOUND,
                    )
                }
            }
        }
    }

    fun initialize() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, needsInitialization = false) }
            when (val result = repository.initialize()) {
                is AppResult.Success -> _state.update { it.copy(isLoading = false, account = result.data) }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, error = result.error, needsInitialization = true)
                }
            }
        }
    }

    fun updateProfile(firstName: String?, lastName: String?) {
        val account = _state.value.account ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, saved = false) }
            when (
                val result = repository.update(
                    expectedVersion = account.version,
                    firstName = firstName?.trim()?.takeIf(String::isNotEmpty),
                    lastName = lastName?.trim()?.takeIf(String::isNotEmpty),
                    idempotencyKey = profileIdempotencyKey,
                )
            ) {
                is AppResult.Success -> {
                    profileIdempotencyKey = UUID.randomUUID().toString()
                    _state.update { it.copy(isLoading = false, account = result.data, saved = true) }
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun replaceAddresses(addresses: List<AddressDraft>) {
        val account = _state.value.account ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, saved = false) }
            when (
                val result = repository.replaceAddresses(
                    expectedVersion = account.version,
                    addresses = addresses,
                    idempotencyKey = addressIdempotencyKey,
                )
            ) {
                is AppResult.Success -> {
                    addressIdempotencyKey = UUID.randomUUID().toString()
                    _state.update { it.copy(isLoading = false, account = result.data, saved = true) }
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            sessionManager.signOut()
            _state.update { it.copy(signedOut = true, account = null, identity = null) }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}
