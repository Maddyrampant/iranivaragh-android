package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.ReconciliationScheduler
import ir.iraniyaragh.core.network.dto.CheckoutAddressDto
import kotlinx.serialization.Serializable

@Serializable
internal data class PendingOperationPayload(
    val authority: String? = null,
    val orderId: String? = null,
    val address: CheckoutAddressDto? = null,
    val shippingQuoteId: String? = null,
    val status: String? = null,
    val paymentId: String? = null,
    val provider: String? = null,
    val amount: String? = null,
    val currency: String? = null,
    val redirectUrl: String? = null,
)

class IdempotencyRunner(
    private val store: IdempotencyStore,
    private val scheduler: ReconciliationScheduler,
) {
    suspend fun <T> run(
        kind: String,
        scope: String,
        fingerprint: String,
        payload: String,
        onSuccess: suspend (String, T) -> Unit = { _, _ -> Unit },
        call: suspend (String) -> AppResult<T>,
    ): AppResult<T> {
        val operation = store.reserve(kind, scope, fingerprint, payload)
        store.recordAttempt(operation.key)
        val result = call(operation.key)
        when (result) {
            is AppResult.Success -> {
                store.markSucceeded(operation.key)
                onSuccess(operation.key, result.data)
            }
            is AppResult.Failure -> {
                if (result.error.isUncertain()) {
                    scheduler.enqueue()
                } else {
                    store.markFailed(operation.key, result.error.asLabel())
                }
            }
        }
        return result
    }
}

internal suspend fun AppResult<CartView>.asCartOutcome(
    variantId: String?,
    refresh: suspend () -> AppResult<CartView>,
): AppResult<CartOutcome> = when (this) {
    is AppResult.Success -> AppResult.Success(CartOutcome.Updated(data))
    is AppResult.Failure -> when {
        error.isQuoteChanged() -> when (val refreshed = refresh()) {
            is AppResult.Success -> AppResult.Success(CartOutcome.QuoteChanged(refreshed.data, error))
            is AppResult.Failure -> AppResult.Failure(error)
        }

        error.isStockConflict() -> when (val refreshed = refresh()) {
            is AppResult.Success -> AppResult.Success(CartOutcome.StockConflict(refreshed.data, variantId, error))
            is AppResult.Failure -> AppResult.Failure(error)
        }

        error.isCouponRejection() -> when (val refreshed = refresh()) {
            is AppResult.Success -> AppResult.Success(CartOutcome.Updated(refreshed.data))
            is AppResult.Failure -> AppResult.Failure(error)
        }

        else -> AppResult.Failure(error)
    }
}

internal fun paymentUncertainError(code: String, message: String) = AppError(
    kind = AppErrorKind.UNKNOWN,
    code = code,
    message = message,
)
