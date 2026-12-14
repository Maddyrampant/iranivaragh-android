package ir.iraniyaragh.app

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/** An activity-scoped handoff holds the latest return until navigation starts on cold launch. */
internal class PaymentReturnInbox {
    private val pending = Channel<String>(Channel.CONFLATED)
    val returns = pending.receiveAsFlow()

    fun accept(link: String?) {
        PaymentReturnLink.parse(link)?.let { pending.trySend(it) }
    }
}
