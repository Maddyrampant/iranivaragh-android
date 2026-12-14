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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CartBadgeViewModel @Inject constructor(
    private val repository: CartRepository,
    sessionManager: SessionManager,
) : ViewModel() {
    private val _itemCount = MutableStateFlow(cartItemCount(repository.cachedCart()))
    val itemCount: StateFlow<Int> = _itemCount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.cart.collect { _itemCount.value = cartItemCount(repository.cachedCart()) }
        }
        if (repository.cachedCart() == null) {
            viewModelScope.launch {
                if (sessionManager.sessionState.value == null) repository.get() else repository.syncAfterLogin()
            }
        }
        viewModelScope.launch {
            sessionManager.sessionState.drop(1).collectLatest { owner ->
                _itemCount.value = cartItemCount(repository.cachedCart())
                if (owner == null) repository.get() else repository.syncAfterLogin()
            }
        }
    }
}

internal fun cartItemCount(cart: CartView?): Int = cart?.lines?.sumOf { it.quantity } ?: 0
