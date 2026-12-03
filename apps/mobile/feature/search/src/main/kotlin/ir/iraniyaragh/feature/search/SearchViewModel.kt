package ir.iraniyaragh.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.SearchPagingSource
import ir.iraniyaragh.core.model.SearchQuery
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val text: String = "",
    val activeQuery: String = "",
    val popular: List<String> = emptyList(),
    val suggestions: List<ProductSummary> = emptyList(),
    val correctedQuery: String? = null,
    val error: AppError? = null,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val _text = MutableStateFlow("")
    private val _query = MutableStateFlow(SearchQuery(q = ""))

    val products: Flow<PagingData<ProductSummary>> = _query
        .flatMapLatest { query ->
            Pager(PagingConfig(pageSize = 24, enablePlaceholders = false)) {
                SearchPagingSource(repository, query)
            }.flow
        }
        .cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            when (val result = repository.popularSearches()) {
                is AppResult.Success -> _state.update { it.copy(popular = result.data) }
                is AppResult.Failure -> Unit
            }
        }
        viewModelScope.launch {
            _text.debounce(250).distinctUntilChanged().collect { text ->
                if (text.length < 2) {
                    _state.update { it.copy(suggestions = emptyList(), correctedQuery = null) }
                    return@collect
                }
                when (val result = repository.suggest(SearchQuery(q = text))) {
                    is AppResult.Success -> _state.update {
                        it.copy(
                            suggestions = result.data.page.items,
                            correctedQuery = result.data.correctedQuery,
                        )
                    }
                    is AppResult.Failure -> _state.update { it.copy(suggestions = emptyList()) }
                }
            }
        }
    }

    fun onQueryChange(text: String) {
        _text.value = text
        _state.update { it.copy(text = text, error = null) }
    }

    fun submit() {
        val text = _text.value.trim()
        if (text.length !in 2..150) {
            _state.update {
                it.copy(error = AppError(AppErrorKind.VALIDATION, code = "VALIDATION_ERROR"), suggestions = emptyList())
            }
            return
        }
        _query.value = SearchQuery(q = text)
        _state.update { it.copy(activeQuery = text) }
    }

    fun selectSuggestion(text: String) {
        onQueryChange(text)
        submit()
    }

    fun recordClick(productId: String) {
        val query = _query.value.q
        if (query.length in 2..150) {
            viewModelScope.launch { repository.recordSearchClick(query, productId) }
        }
    }
}
