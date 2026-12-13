package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartReorderRepository
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.CartDataDto
import ir.iraniyaragh.core.network.dto.CartMergeDataDto
import ir.iraniyaragh.core.network.dto.CartMutationRequestDto
import ir.iraniyaragh.core.network.dto.CouponRequestDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CartRepositoryImpl @Inject constructor(
    private val guestApi: GuestCartApi,
    private val cartApi: CartApi,
    private val json: Json,
    private val sessionManager: SessionManager,
    private val cookies: GuestCartCookieJar,
    private val idempotency: IdempotencyRunner,
    private val idempotencyStore: IdempotencyStore,
) : CartRepository, CartReorderRepository {
    private val _cart = MutableStateFlow<CartView?>(null)
    override val cart: StateFlow<CartView?> = _cart.asStateFlow()

    override suspend fun get(): AppResult<CartView> = currentCart()

    internal fun adoptAccountCart(session: SessionIdentity, data: CartView) {
        if (sessionManager.sessionState.value == session) _cart.value = data
    }

    override suspend fun add(variantId: String, quantity: Int): AppResult<CartOutcome> {
        quantityError(quantity)?.let { return AppResult.Failure(it) }
        val body = CartMutationRequestDto(variantId, quantity)
        return mutate(
            kind = "CART_ADD",
            scope = operationScope(),
            fingerprint = "add:$variantId:$quantity",
            payload = "{\"variantId\":\"$variantId\",\"quantity\":$quantity}",
            variantId = variantId,
        ) { key -> executeCart { if (isAuthenticated()) cartApi.add(key, body) else guestApi.add(key, body) } }
    }

    override suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome> {
        quantityError(quantity)?.let { return AppResult.Failure(it) }
        val body = CartMutationRequestDto(variantId, quantity)
        return mutate(
            kind = "CART_SET",
            scope = operationScope(),
            fingerprint = "set:$variantId:$quantity",
            payload = "{\"variantId\":\"$variantId\",\"quantity\":$quantity}",
            variantId = variantId,
        ) { key -> executeCart { if (isAuthenticated()) cartApi.set(variantId, key, body) else guestApi.set(variantId, key, body) } }
    }

    override suspend fun remove(variantId: String): AppResult<CartOutcome> = mutate(
        kind = "CART_REMOVE",
        scope = operationScope(),
        fingerprint = "remove:$variantId",
        payload = "{\"variantId\":\"$variantId\"}",
        variantId = variantId,
    ) { key -> executeCart { if (isAuthenticated()) cartApi.remove(variantId, key) else guestApi.remove(variantId, key) } }

    override suspend fun applyCoupon(code: String): AppResult<CartOutcome> {
        if (code.isBlank() || code.length > 64) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        }
        if (!isAuthenticated()) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
        }
        val result = executeCart { cartApi.applyCoupon(CouponRequestDto(code.trim())) }
        return result.asCartOutcome(null) { currentCart() }
    }

    override suspend fun removeCoupon(): AppResult<CartOutcome> {
        if (!isAuthenticated()) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
        }
        val result = executeCart { cartApi.removeCoupon() }
        return result.asCartOutcome(null) { currentCart() }
    }

    override suspend fun reorder(orderId: String): AppResult<CartView> {
        if (!reorderIdPattern.matches(orderId)) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        }
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
        val scope = "user:${identity.userId}:order:$orderId"
        val operation = idempotencyStore.reserve(CART_REORDER_KIND, scope, "reorder:$orderId", """{"orderId":"$orderId"}""")
        if (operation.attempts > 0 && !reorderReplayStillSafe(operation.createdAt, System.currentTimeMillis())) {
            // The server's idempotency history expires. Never resend an ambiguous old attempt.
            return AppResult.Failure(AppError(AppErrorKind.CONFLICT, code = "REORDER_REVIEW_CART"))
        }
        if (sessionManager.sessionState.value?.generation != identity.generation) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        }
        idempotencyStore.recordAttempt(operation.key)
        val result = executeEnvelope(json, { cartApi.reorder(orderId, operation.key) }) { payload ->
            payload.cart.toDomainOrNull()?.takeIf {
                !it.id.isNullOrBlank() && it.lines.isNotEmpty() && it.lines.size == payload.cart.lines.size
            }
        }
        when (result) {
            is AppResult.Success -> idempotencyStore.markSucceeded(operation.key)
            is AppResult.Failure -> {
                // Transport ambiguity and authentication changes preserve the key for an explicit retry.
                if (!result.error.isUncertain() && result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                    idempotencyStore.markFailed(operation.key, result.error.asLabel())
                }
            }
        }
        if (sessionManager.sessionState.value?.generation != identity.generation) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        }
        if (result is AppResult.Success) _cart.value = result.data
        return result
    }

    override suspend fun syncAfterLogin(): AppResult<CartOutcome> {
        if (!isAuthenticated()) return currentCart().mapOf()
        if (!cookies.hasGuestSession()) return currentCart().mapOf()
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        val scope = "user:${identity.userId}"
        val result = idempotency.run(
            kind = "CART_MERGE",
            scope = scope,
            fingerprint = "guest-cart",
            payload = "{}",
        ) { key -> executeMerge { cartApi.mergeGuest(key) } }
        if (result is AppResult.Success) cookies.clear()
        return result
    }

    private suspend fun mutate(
        kind: String,
        scope: String,
        fingerprint: String,
        payload: String,
        variantId: String?,
        call: suspend (String) -> AppResult<CartView>,
    ): AppResult<CartOutcome> {
        if (!isAuthenticated()) ensureGuestSession().let { result ->
            if (result is AppResult.Failure) return AppResult.Failure(result.error)
        }
        return idempotency.run(kind, scope, fingerprint, payload, call = call)
            .asCartOutcome(variantId) { currentCart() }
    }

    private suspend fun currentCart(): AppResult<CartView> = if (isAuthenticated()) {
        executeCart { cartApi.get() }
    } else {
        val session = ensureGuestSession()
        if (session is AppResult.Failure) {
            AppResult.Failure(session.error)
        } else {
            executeCart { guestApi.get() }
        }
    }

    private suspend fun ensureGuestSession(): AppResult<Unit> {
        if (cookies.hasGuestSession()) return AppResult.Success(Unit)
        val result = executeVoid(json) { guestApi.createSession() }
        if (result is AppResult.Failure) cookies.clear()
        return result
    }

    private suspend fun executeCart(
        call: suspend () -> Response<ApiEnvelope<CartDataDto>>,
    ): AppResult<CartView> = executeEnvelope(json, call) { it.cart.toDomainOrNull() }
        .also { result ->
            if (result is AppResult.Success) _cart.value = result.data
        }

    private suspend fun executeMerge(
        call: suspend () -> Response<ApiEnvelope<CartMergeDataDto>>,
    ): AppResult<CartOutcome> = executeEnvelope(json, call) { data ->
        data.cart.toDomainOrNull()?.let { cart ->
            CartOutcome.Updated(cart, data.warnings.map { it.toDomain() })
        }
    }.also { result ->
        if (result is AppResult.Success) publishCart(result.data)
    }

    private fun publishCart(outcome: CartOutcome) {
        when (outcome) {
            is CartOutcome.Updated -> _cart.value = outcome.cart
            is CartOutcome.QuoteChanged -> _cart.value = outcome.cart
            is CartOutcome.StockConflict -> outcome.cart?.let { _cart.value = it }
        }
    }

    private fun isAuthenticated(): Boolean = sessionManager.sessionState.value != null

    private fun operationScope(): String = sessionManager.sessionState.value?.userId?.let { "user:$it" } ?: "guest"

    private fun quantityError(quantity: Int): AppError? = when {
        quantity !in 1..999_999 -> AppError(AppErrorKind.VALIDATION, code = "CART_QUANTITY_INVALID")
        else -> null
    }
}

internal const val CART_REORDER_KIND = "CART_REORDER"
private const val REORDER_SAFE_REPLAY_MS = 23L * 60L * 60L * 1_000L

internal fun reorderReplayStillSafe(createdAt: Long, now: Long): Boolean =
    now >= createdAt && now - createdAt < REORDER_SAFE_REPLAY_MS

private val reorderIdPattern = Regex("[A-Za-z0-9_-]{1,191}")

private fun AppResult<CartView>.mapOf(): AppResult<CartOutcome> = when (this) {
    is AppResult.Success -> AppResult.Success(CartOutcome.Updated(data))
    is AppResult.Failure -> AppResult.Failure(error)
}
