package ir.iraniyaragh.feature.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.GuestWishlistStore
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.model.WishlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class WishlistEntry(val slug: String, val isLocal: Boolean)

data class WishlistUiState(
    val entries: List<WishlistEntry> = emptyList(),
    val identity: SessionIdentity? = null,
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val repository: WishlistRepository,
    private val guestStore: GuestWishlistStore,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(WishlistUiState())
    val state: StateFlow<WishlistUiState> = _state.asStateFlow()
    private var identity: SessionIdentity? = null
    private var guestSlugs: List<String> = emptyList()
    private var remoteItems: List<WishlistItem> = emptyList()
    private var mergedGeneration: String? = null
    private var mergeInFlight = false

    init {
        viewModelScope.launch {
            sessionManager.sessionState.collect { value -> onIdentityChanged(value) }
        }
        viewModelScope.launch {
            guestStore.slugs.collect { value -> onGuestChanged(value) }
        }
    }

    fun load() {
        val current = identity ?: run {
            publish()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.get()) {
                is AppResult.Success -> {
                    remoteItems = result.data
                    publish(isLoading = false)
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun toggle(slug: String, enabled: Boolean) {
        val current = identity
        if (current == null) {
            viewModelScope.launch { guestStore.set(slug, enabled) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            when (
                val result = repository.set(
                    slug = slug,
                    enabled = enabled,
                    idempotencyKey = UUID.randomUUID().toString(),
                )
            ) {
                is AppResult.Success -> {
                    remoteItems = result.data
                    publish(isLoading = false)
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private fun onIdentityChanged(value: SessionIdentity?) {
        val previous = identity
        identity = value
        if (value == null) {
            remoteItems = emptyList()
            mergedGeneration = null
            publish()
            return
        }
        publish()
        if (guestSlugs.isNotEmpty() && mergedGeneration != value.generation) {
            mergeGuest(value)
        } else if (previous?.generation != value.generation) {
            load()
        }
    }

    private fun onGuestChanged(value: List<String>) {
        guestSlugs = value
        val current = identity
        if (current != null && value.isNotEmpty() && mergedGeneration != current.generation) mergeGuest(current)
        publish()
    }

    private fun mergeGuest(current: SessionIdentity) {
        if (mergeInFlight) return
        mergeInFlight = true
        val slugs = guestSlugs
        viewModelScope.launch {
            when (val result = repository.merge(slugs, UUID.randomUUID().toString())) {
                is AppResult.Success -> {
                    mergedGeneration = current.generation
                    remoteItems = result.data
                    guestStore.clear()
                    publish()
                }

                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
            mergeInFlight = false
        }
    }

    private fun publish(isLoading: Boolean = false) {
        val merged = if (identity == null) {
            guestSlugs.map { WishlistEntry(it, isLocal = true) }
        } else {
            remoteItems.map { WishlistEntry(it.slug, isLocal = false) } +
                guestSlugs.filterNot { slug -> remoteItems.any { it.slug == slug } }
                    .map { WishlistEntry(it, isLocal = true) }
        }
        _state.update { it.copy(entries = merged, identity = identity, isLoading = isLoading) }
    }
}
