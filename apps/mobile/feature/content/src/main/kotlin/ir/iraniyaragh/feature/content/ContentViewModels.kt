package ir.iraniyaragh.feature.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.BlogPage
import ir.iraniyaragh.core.model.BlogPost
import ir.iraniyaragh.core.model.BlogRepository
import ir.iraniyaragh.core.model.ReviewEligibility
import ir.iraniyaragh.core.model.ReviewPage
import ir.iraniyaragh.core.model.ReviewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BlogListUiState(
    val page: BlogPage? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class BlogListViewModel @Inject constructor(
    private val repository: BlogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BlogListUiState())
    val state: StateFlow<BlogListUiState> = _state.asStateFlow()

    init {
        load(1)
    }

    fun load(page: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.list(page)) {
                is AppResult.Success -> _state.update { it.copy(page = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}

data class BlogDetailUiState(
    val post: BlogPost? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class BlogDetailViewModel @Inject constructor(
    private val repository: BlogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BlogDetailUiState())
    val state: StateFlow<BlogDetailUiState> = _state.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.detail(slug)) {
                is AppResult.Success -> _state.update { it.copy(post = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }
}

data class ReviewsUiState(
    val page: ReviewPage? = null,
    val eligibility: ReviewEligibility? = null,
    val rating: Int = 5,
    val title: String = "",
    val body: String = "",
    val formInitialized: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
    val validationMessageKey: Int? = null,
    val messageKey: Int? = null,
)

@HiltViewModel
class ReviewsViewModel @Inject constructor(
    private val repository: ReviewRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ReviewsUiState())
    val state: StateFlow<ReviewsUiState> = _state.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _state.update { it.copy(error = null, validationMessageKey = null) }
            when (val result = repository.list(slug)) {
                is AppResult.Success -> _state.update { it.copy(page = result.data) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
        viewModelScope.launch {
            when (val result = repository.eligibility(slug)) {
                is AppResult.Success -> _state.update { current ->
                    if (current.formInitialized) {
                        current.copy(eligibility = result.data)
                    } else {
                        val review = result.data.review
                        current.copy(
                            eligibility = result.data,
                            formInitialized = true,
                            rating = review?.rating ?: current.rating,
                            title = review?.title.orEmpty(),
                            body = review?.body.orEmpty(),
                        )
                    }
                }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
        }
    }

    fun setRating(value: Int) {
        _state.update { it.copy(rating = value.coerceIn(1, 5)) }
    }

    fun setTitle(value: String) {
        _state.update { it.copy(title = value) }
    }

    fun setBody(value: String) {
        _state.update { it.copy(body = value) }
    }

    fun submit(slug: String) {
        val current = _state.value
        val validation = validate(current)
        if (validation != null) {
            _state.update { it.copy(error = validation.first, validationMessageKey = validation.second) }
            return
        }
        val title = current.title.trim().takeIf { it.isNotBlank() }
        val body = current.body.trim()
        viewModelScope.launch {
            _state.update {
                it.copy(isSubmitting = true, error = null, validationMessageKey = null, messageKey = null)
            }
            val existing = current.eligibility?.review
            val result = if (existing == null) {
                repository.create(slug, current.rating, title, body)
            } else {
                repository.update(existing.id, existing.version, current.rating, title, body)
            }
            when (result) {
                is AppResult.Success -> {
                    _state.update { it.copy(isSubmitting = false, messageKey = R.string.reviews_saved, body = "") }
                    load(slug)
                }
                is AppResult.Failure -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null, validationMessageKey = null) }
    }

    fun dismissMessage() {
        _state.update { it.copy(messageKey = null) }
    }

    private fun validate(state: ReviewsUiState): Pair<AppError, Int>? = when {
        state.rating !in 1..5 ->
            AppError(AppErrorKind.VALIDATION) to R.string.reviews_validation_rating
        state.body.trim().length !in 10..2000 ->
            AppError(AppErrorKind.VALIDATION) to R.string.reviews_validation_body
        else -> null
    }
}
