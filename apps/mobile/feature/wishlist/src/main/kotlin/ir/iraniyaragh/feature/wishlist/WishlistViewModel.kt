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
import kotlinx.coroutines.flow.collectLatest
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
    private var mergeInFlight: SessionIdentity? = null
    private var readVersion = 0L
    val currentSession = sessionManager.sessionState

    private fun ownsWishlist(owner: SessionIdentity?) = identity == owner && currentSession.value == owner

    init {
        viewModelScope.launch {
            currentSession.collectLatest { value -> onIdentityChanged(value) }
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
        if (!ownsWishlist(current) || _state.value.isLoading || mergeInFlight == current) return
        _state.update { it.copy(isLoading = true, error = null) }
        val version = ++readVersion
        viewModelScope.launch {
            if (!ownsWishlist(current)) return@launch
            val result = repository.get(current)
            if (!ownsWishlist(current) || readVersion != version) return@launch
            when (result) {
                is AppResult.Success -> {
                    remoteItems = result.data
                    publish(isLoading = false)
                }

                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun toggle(slug: String, enabled: Boolean) {
        val current = currentSession.value
        if (!ownsWishlist(current) || _state.value.isLoading) return
        if (current == null) {
            viewModelScope.launch { if (ownsWishlist(null)) guestStore.set(slug, enabled) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            if (!ownsWishlist(current)) return@launch
            val result = repository.set(current, slug, enabled, UUID.randomUUID().toString())
            if (!ownsWishlist(current)) return@launch
            when (result) {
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
        if (previous != value) {
            remoteItems = emptyList()
            mergedGeneration = null
            _state.value = WishlistUiState(identity = value)
        }
        if (!ownsWishlist(value)) return
        if (value == null) publish()
        else if (guestSlugs.isNotEmpty() && mergedGeneration != value.generation) mergeGuest(value)
        else load()
    }

    private fun onGuestChanged(value: List<String>) {
        guestSlugs = value
        val current = identity
        if (!ownsWishlist(current)) return
        if (current != null && value.isNotEmpty() && mergedGeneration != current.generation) mergeGuest(current)
        publish(isLoading = _state.value.isLoading)
    }

    private fun mergeGuest(current: SessionIdentity) {
        if (mergeInFlight == current || !ownsWishlist(current)) return
        mergeInFlight = current
        ++readVersion
        _state.update { it.copy(isLoading = true, error = null) }
        val slugs = guestSlugs
        viewModelScope.launch {
            try {
                if (!ownsWishlist(current)) return@launch
                val result = repository.merge(current, slugs, UUID.randomUUID().toString())
                if (!ownsWishlist(current)) return@launch
                when (result) {
                    is AppResult.Success -> {
                        mergedGeneration = current.generation
                        remoteItems = result.data
                        guestStore.clearIfUnchanged(slugs) { ownsWishlist(current) }
                        if (ownsWishlist(current)) publish()
                    }

                    is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                }
            } finally {
                if (mergeInFlight == current) mergeInFlight = null
            }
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
