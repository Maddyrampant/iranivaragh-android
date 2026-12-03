package ir.iraniyaragh.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.Category
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoriesUiState(
    val isLoading: Boolean = false,
    val categories: List<Category> = emptyList(),
    val brands: List<Brand> = emptyList(),
    val error: AppError? = null,
    val partialFailure: AppError? = null,
    val hasLoaded: Boolean = false,
)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CategoriesUiState())
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, partialFailure = null) }
            val (categoriesResult, brandsResult) = coroutineScope {
                val categories = async { repository.categories() }
                val brands = async { repository.brands() }
                categories.await() to brands.await()
            }
            val categoriesFailure = (categoriesResult as? AppResult.Failure)?.error
            val brandsFailure = (brandsResult as? AppResult.Failure)?.error
            if (categoriesFailure != null && brandsFailure != null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = categoriesFailure,
                        partialFailure = null,
                        hasLoaded = true,
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    categories = (categoriesResult as? AppResult.Success)?.data.orEmpty(),
                    brands = (brandsResult as? AppResult.Success)?.data.orEmpty(),
                    error = null,
                    partialFailure = categoriesFailure ?: brandsFailure,
                    hasLoaded = true,
                )
            }
        }
    }
}

internal fun filterCategories(categories: List<Category>, query: String): List<Category> {
    val term = normalizeCategoryQuery(query)
    if (term.isEmpty()) return categories
    return categories.filter { category -> category.matches(term) }
}

private fun Category.matches(term: String): Boolean =
    normalizeCategoryQuery(name).contains(term) || children.any { it.matches(term) }

private fun normalizeCategoryQuery(value: String): String = value
    .trim()
    .lowercase()
    .replace('ي', 'ی')
    .replace('ك', 'ک')
    .replace("\u200c", " ")
    .replace(Regex("\\s+"), " ")
