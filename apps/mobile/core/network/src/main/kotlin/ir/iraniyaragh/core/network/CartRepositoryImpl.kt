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
import ir.iraniyaragh.core.network.dto.CartMutationRequestDto
import ir.iraniyaragh.core.network.dto.CouponRequestDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private data class OwnedCart(val owner: SessionIdentity?, val value: CartView)
    private val snapshot = MutableStateFlow<OwnedCart?>(null)
    private val mergeLock = Mutex()
    private val guestSessionLock = Mutex()
    override val cart: Flow<CartView?> = combine(sessionManager.sessionState, snapshot) { _, _ -> cachedCart() }

    override fun cachedCart(): CartView? = snapshot.value
        ?.takeIf { it.owner == sessionManager.sessionState.value }
        ?.value

    override suspend fun get(): AppResult<CartView> = currentCart(sessionManager.sessionState.value)

    internal fun adoptAccountCart(session: SessionIdentity, data: CartView) {
        remember(session, data)
    }

    private fun remember(owner: SessionIdentity?, value: CartView) {
        snapshot.update { previous -> if (isCurrent(owner)) OwnedCart(owner, value) else previous }
    }

    override suspend fun add(variantId: String, quantity: Int): AppResult<CartOutcome> {
        quantityError(quantity)?.let { return AppResult.Failure(it) }
        val owner = sessionManager.sessionState.value
        val body = CartMutationRequestDto(variantId, quantity)
        return mutate(
            owner = owner,
            kind = "CART_ADD",
            fingerprint = "add:$variantId:$quantity",
            payload = "{\"variantId\":\"$variantId\",\"quantity\":$quantity}",
            variantId = variantId,
        ) { key -> executeCart(owner) { if (owner != null) cartApi.add(key, body, owner) else guestApi.add(key, body) } }
    }

    override suspend fun set(variantId: String, quantity: Int): AppResult<CartOutcome> {
        quantityError(quantity)?.let { return AppResult.Failure(it) }
        val owner = sessionManager.sessionState.value
        val body = CartMutationRequestDto(variantId, quantity)
        return mutate(
            owner = owner,
            kind = "CART_SET",
            fingerprint = "set:$variantId:$quantity",
            payload = "{\"variantId\":\"$variantId\",\"quantity\":$quantity}",
            variantId = variantId,
        ) { key -> executeCart(owner) { if (owner != null) cartApi.set(variantId, key, body, owner) else guestApi.set(variantId, key, body) } }
    }

    override suspend fun remove(variantId: String): AppResult<CartOutcome> {
        val owner = sessionManager.sessionState.value
        return mutate(
            owner = owner,
            kind = "CART_REMOVE",
            fingerprint = "remove:$variantId",
            payload = """{"variantId":"$variantId"}""",
            variantId = variantId,
        ) { key -> executeCart(owner) {
            if (owner != null) cartApi.remove(variantId, key, owner) else guestApi.remove(variantId, key)
        } }
    }

    override suspend fun applyCoupon(code: String): AppResult<CartOutcome> {
        if (code.isBlank() || code.length > 64) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        }
        val owner = sessionManager.sessionState.value ?: return accountRequired()
        val result = executeCart(owner) { cartApi.applyCoupon(CouponRequestDto(code.trim()), owner) }
        return if (!isCurrent(owner)) sessionChanged() else result.asCartOutcome(null) { currentCart(owner) }
    }

    override suspend fun removeCoupon(): AppResult<CartOutcome> {
        val owner = sessionManager.sessionState.value ?: return accountRequired()
        val result = executeCart(owner) { cartApi.removeCoupon(owner) }
        return if (!isCurrent(owner)) sessionChanged() else result.asCartOutcome(null) { currentCart(owner) }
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
        if (!isCurrent(identity)) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        }
        idempotencyStore.recordAttempt(operation.key)
        val result = executeEnvelope(json, { cartApi.reorder(orderId, operation.key, identity) }) { payload ->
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
        if (!isCurrent(identity)) {
            return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        }
        if (result is AppResult.Success) remember(identity, result.data)
        return result
    }

    override suspend fun syncAfterLogin(): AppResult<CartOutcome> {
        val owner = sessionManager.sessionState.value
        return mergeLock.withLock {
            if (!isCurrent(owner)) return@withLock sessionChanged()
            if (owner == null || !cookies.hasGuestSession()) return@withLock currentCart(owner).mapOf()
            val guest = cookies.guestSessionSnapshot()
            val scope = "user:${owner.userId}"
            val result = idempotency.run(
                kind = "CART_MERGE",
                scope = scope,
                fingerprint = "guest-cart",
                payload = "{}",
            ) { key ->
                if (!isCurrent(owner)) return@run sessionChanged()
                executeEnvelope(json, { cartApi.mergeGuest(key, owner) }) { data ->
                    data.cart.toDomainOrNull()?.let { CartOutcome.Updated(it, data.warnings.map { warning -> warning.toDomain() }) }
                }
            }
            if (!isCurrent(owner)) return@withLock sessionChanged()
            if (result is AppResult.Success) {
                remember(owner, result.data.cart)
                cookies.clearIfGuestSession(guest)
            }
            result
        }
    }

    private suspend fun mutate(
        owner: SessionIdentity?,
        kind: String,
        fingerprint: String,
        payload: String,
        variantId: String?,
        call: suspend (String) -> AppResult<CartView>,
    ): AppResult<CartOutcome> {
        if (!isCurrent(owner)) return sessionChanged()
        if (owner == null) ensureGuestSession().let { result ->
            if (result is AppResult.Failure) return result
        }
        if (!isCurrent(owner)) return sessionChanged()
        val scope = owner?.let { "user:${it.userId}" } ?: "guest"
        val result = idempotency.run(kind, scope, fingerprint, payload, call = call)
        return if (!isCurrent(owner)) sessionChanged() else result.asCartOutcome(variantId) { currentCart(owner) }
    }

    private suspend fun currentCart(owner: SessionIdentity?): AppResult<CartView> {
        if (!isCurrent(owner)) return sessionChanged()
        val result = if (owner != null) {
            executeCart(owner) { cartApi.get(owner) }
        } else {
            val session = ensureGuestSession()
            if (session is AppResult.Failure) session else executeCart(owner) { guestApi.get() }
        }
        return if (isCurrent(owner)) result else sessionChanged()
    }

    private suspend fun ensureGuestSession(): AppResult<Unit> = guestSessionLock.withLock {
        if (!isCurrent(null)) return@withLock sessionChanged()
        if (cookies.hasGuestSession()) return@withLock AppResult.Success(Unit)
        executeVoid(json) { guestApi.createSession() }
    }

    private suspend fun executeCart(
        owner: SessionIdentity?,
        call: suspend () -> Response<ApiEnvelope<CartDataDto>>,
    ): AppResult<CartView> {
        if (!isCurrent(owner)) return sessionChanged()
        val result = executeEnvelope(json, call) { it.cart.toDomainOrNull() }
        // Keep the actual server outcome for idempotency, but publish only to its original owner.
        if (result is AppResult.Success) remember(owner, result.data)
        return result
    }

    private fun isCurrent(owner: SessionIdentity?) = sessionManager.sessionState.value == owner

    private fun sessionChanged() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))

    private fun accountRequired() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))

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
