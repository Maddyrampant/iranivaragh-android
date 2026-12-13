package ir.iraniyaragh.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CartBadgeViewModel @Inject constructor(
    private val repository: CartRepository,
    sessionManager: SessionManager,
) : ViewModel() {
    private val _itemCount = MutableStateFlow(cartItemCount(repository.cart.value))
    val itemCount: StateFlow<Int> = _itemCount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.cart.map(::cartItemCount).collect { _itemCount.value = it }
        }
        if (repository.cart.value == null) {
            viewModelScope.launch { repository.get() }
        }
        viewModelScope.launch {
            sessionManager.sessionState
                .map { it?.generation ?: GUEST_SESSION }
                .distinctUntilChanged()
                .drop(1)
                .collect { generation ->
                    _itemCount.value = 0
                    if (generation == GUEST_SESSION) repository.get() else repository.syncAfterLogin()
                }
        }
    }
}

internal fun cartItemCount(cart: CartView?): Int = cart?.lines?.sumOf { it.quantity } ?: 0

private const val GUEST_SESSION = "guest"
