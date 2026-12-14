package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import kotlinx.coroutines.flow.StateFlow

enum class IdempotencyOperationState { PENDING, SUCCEEDED, FAILED }

data class IdempotencyOperation(
    val key: String,
    val kind: String,
    val scope: String,
    val fingerprint: String,
    val state: IdempotencyOperationState,
    val attempts: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val lastError: String?,
    val payload: String,
)

interface IdempotencyStore {
    suspend fun reserve(kind: String, scope: String, fingerprint: String, payload: String): IdempotencyOperation
    suspend fun markSucceeded(key: String)
    suspend fun markFailed(key: String, error: String)
    suspend fun recordAttempt(key: String)
    suspend fun recoverable(): List<IdempotencyOperation>
    suspend fun find(kind: String, scope: String): IdempotencyOperation?
    suspend fun updatePayload(key: String, payload: String)
}

interface ReconciliationScheduler {
    fun enqueue()
}

interface PaymentRedirectPolicy {
    val allowedHosts: Set<String>
}

interface PaymentHandoffLauncher {
    fun launch(url: String): AppResult<Unit>
}

interface CartRepository {
    val cart: kotlinx.coroutines.flow.Flow<CartView?>

    /** Reads only the most recent snapshot belonging to the current session. */
    fun cachedCart(): CartView? = (cart as? StateFlow<CartView?>)?.value

    suspend fun get(): AppResult<CartView>
    suspend fun add(variantId: String, quantity: Int): AppResult<CartOutcome>
    suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome>
    suspend fun remove(variantId: String): AppResult<CartOutcome>
    suspend fun applyCoupon(code: String): AppResult<CartOutcome>
    suspend fun removeCoupon(): AppResult<CartOutcome>
    suspend fun syncAfterLogin(): AppResult<CartOutcome>
}

/** Repeat purchase adds previous order lines to the current account cart, never creates an order. */
interface CartReorderRepository {
    suspend fun reorder(orderId: String): AppResult<CartView>
}

interface CheckoutRepository {
    suspend fun destinations(): AppResult<DeliveryGeography>
    suspend fun preview(address: CheckoutAddress): AppResult<CheckoutPreview>
    suspend fun create(address: CheckoutAddress, shippingQuoteId: String): AppResult<CheckoutOutcome>
}

interface OrderRepository {
    suspend fun list(page: Int, perPage: Int): AppResult<OrderPage>
    suspend fun detail(orderId: String): AppResult<OrderDetail>
    suspend fun cancel(orderId: String): AppResult<CancelledOrder>
}

interface PaymentRepository {
    suspend fun initiate(orderId: String): AppResult<PaymentInitiation>
    suspend fun lastInitiation(orderId: String): AppResult<PaymentInitiation?>
    suspend fun verify(authority: String, status: String?): AppResult<PaymentOutcome>
    suspend fun reconcile(operation: IdempotencyOperation): AppResult<Unit>
}

interface PendingOperationReconciler {
    suspend fun reconcile(operation: IdempotencyOperation): AppResult<Unit>
}
