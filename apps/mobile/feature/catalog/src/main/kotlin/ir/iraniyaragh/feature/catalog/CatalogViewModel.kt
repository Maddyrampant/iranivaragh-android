package ir.iraniyaragh.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CategoryFilters
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ProductPagingSource
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.ProductSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CatalogUiState(
    val filters: CategoryFilters = CategoryFilters(emptyList()),
    val isLoadingFilters: Boolean = false,
    val filterError: AppError? = null,
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _query = MutableStateFlow(ProductQuery())
    val query: StateFlow<ProductQuery> = _query.asStateFlow()

    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    val products: Flow<PagingData<ProductSummary>> = _query
        .flatMapLatest { query ->
            Pager(PagingConfig(pageSize = 24, enablePlaceholders = false)) {
                ProductPagingSource(repository, query)
            }.flow
        }
        .cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            _query.distinctUntilChangedBy { it.categoryId }.collect { query ->
                loadFilters(query.categoryId)
            }
        }
    }

    fun setScope(categoryId: String?, brandId: String?) {
        _query.update { it.copy(categoryId = categoryId, brandId = brandId) }
    }

    fun setSort(sortBy: String, sortDir: String?) {
        _query.update { it.copy(sortBy = sortBy, sortDir = sortDir) }
    }

    fun toggleAvailable() {
        _query.update { it.copy(available = if (it.available == true) null else true) }
    }

    fun toggleDiscounted() {
        _query.update { it.copy(discounted = if (it.discounted == true) null else true) }
    }

    fun toggleAttribute(code: String, optionCode: String) {
        _query.update { current ->
            val next = current.attributes.toMutableMap()
            if (next[code] == optionCode) next.remove(code) else next[code] = optionCode
            current.copy(attributes = next)
        }
    }

    fun clearFilters() {
        _query.update {
            ProductQuery(
                categoryId = it.categoryId,
                brandId = it.brandId,
            )
        }
    }

    fun retryFilters() {
        viewModelScope.launch { loadFilters(_query.value.categoryId) }
    }

    private suspend fun loadFilters(categoryId: String?) {
        if (categoryId == null) {
            _state.update { it.copy(filters = CategoryFilters(emptyList()), isLoadingFilters = false, filterError = null) }
            return
        }
        _state.update { it.copy(isLoadingFilters = true, filterError = null) }
        when (val result = repository.categoryFilters(categoryId)) {
            is AppResult.Success -> _state.update {
                it.copy(filters = result.data, isLoadingFilters = false, filterError = null)
            }
            is AppResult.Failure -> _state.update {
                it.copy(isLoadingFilters = false, filterError = result.error)
            }
        }
    }
}
