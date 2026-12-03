package ir.iraniyaragh.feature.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ShopContent
import ir.iraniyaragh.core.model.StorefrontSupport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShopUiState(
    val isLoading: Boolean = false,
    val content: ShopContent? = null,
    val support: StorefrontSupport? = null,
    val error: AppError? = null,
    val showingCachedContent: Boolean = false,
)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ShopUiState())
    val state: StateFlow<ShopUiState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            when (val result = repository.storefrontSupport()) {
                is AppResult.Success -> _state.update { it.copy(support = result.data) }
                is AppResult.Failure -> Unit
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.shop()) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        isLoading = false,
                        content = result.data,
                        error = result.partialFailure,
                        showingCachedContent = result.notModified,
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
