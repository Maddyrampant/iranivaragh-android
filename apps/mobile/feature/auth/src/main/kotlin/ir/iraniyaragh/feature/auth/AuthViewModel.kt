package ir.iraniyaragh.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.IranianMobile
import ir.iraniyaragh.core.model.AuthRepository
import ir.iraniyaragh.core.model.OtpCode
import ir.iraniyaragh.core.model.OtpDeliveryStatus
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

const val AUTH_ERROR_INVALID_MOBILE = "INVALID_MOBILE"
const val AUTH_ERROR_INVALID_CODE = "INVALID_OTP_CODE"
const val AUTH_ERROR_NO_CHALLENGE = "NO_OTP_CHALLENGE"

data class AuthUiState(
    val mobile: String = "",
    val challengeId: String? = null,
    val code: String = "",
    val deviceName: String = "",
    val deliveryStatus: OtpDeliveryStatus? = null,
    val resendAfterSeconds: Int = 0,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val isSignedIn: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onMobileChange(value: String) {
        _state.update { it.copy(mobile = value, error = null) }
    }

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value, error = null) }
    }

    fun onDeviceNameChange(value: String) {
        _state.update { it.copy(deviceName = value) }
    }

    fun requestOtp() {
        val normalized = IranianMobile.normalize(_state.value.mobile)
        if (normalized == null) {
            _state.update { it.copy(error = validationError(AUTH_ERROR_INVALID_MOBILE)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.requestOtp(normalized, sessionManager.getInstanceId())) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        challengeId = result.data.challengeId,
                        deliveryStatus = result.data.deliveryStatus,
                        resendAfterSeconds = result.data.resendAfterSeconds,
                    )
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun verifyOtp() {
        val challengeId = _state.value.challengeId
        if (challengeId == null) {
            _state.update { it.copy(error = validationError(AUTH_ERROR_NO_CHALLENGE)) }
            return
        }
        val code = OtpCode(_state.value.code.filter(Char::isDigit))
        if (!OtpCode.isValid(code.value)) {
            _state.update { it.copy(error = validationError(AUTH_ERROR_INVALID_CODE)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (
                val result = repository.verifyOtp(
                    challengeId = challengeId,
                    code = code,
                    deviceName = _state.value.deviceName.ifBlank { "Android" },
                    instanceId = sessionManager.getInstanceId(),
                )
            ) {
                is AppResult.Success -> {
                    sessionManager.establish(result.data)
                    _state.update { it.copy(isLoading = false, isSignedIn = true) }
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private fun validationError(code: String): AppError = AppError(AppErrorKind.VALIDATION, code = code)
}

@HiltViewModel
class SessionStatusViewModel @Inject constructor(
    sessionManager: SessionManager,
) : ViewModel() {
    val sessionState: StateFlow<SessionIdentity?> = sessionManager.sessionState
}
