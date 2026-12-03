package ir.iraniyaragh.app

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object PaymentReturnHandler {
    private val _returns = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val returns: SharedFlow<String> = _returns.asSharedFlow()

    fun publish(orderId: String) {
        _returns.tryEmit(orderId)
    }
}
