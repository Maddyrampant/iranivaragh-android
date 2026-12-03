package ir.iraniyaragh.feature.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.model.SupportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PublicSupportUiState(
    val config: SupportConfig? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val repository: SupportRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PublicSupportUiState())
    val state: StateFlow<PublicSupportUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.config()) {
                is AppResult.Success -> _state.update {
                    it.copy(config = result.data, isLoading = false, error = null)
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
