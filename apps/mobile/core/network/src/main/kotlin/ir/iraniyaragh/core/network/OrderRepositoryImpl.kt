package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CancelledOrder
import ir.iraniyaragh.core.model.OrderDetail
import ir.iraniyaragh.core.model.OrderPage
import ir.iraniyaragh.core.model.OrderRepository
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.serialization.json.Json
import javax.inject.Inject

class OrderRepositoryImpl @Inject constructor(
    private val api: OrderApi,
    private val json: Json,
    private val sessionManager: SessionManager,
    private val idempotency: IdempotencyRunner,
) : OrderRepository {
    override suspend fun list(page: Int, perPage: Int): AppResult<OrderPage> {
        val boundedPage = page.coerceIn(1, 10_000)
        val boundedPerPage = perPage.coerceIn(1, 100)
        return executeEnvelope(json, { api.list(boundedPage, boundedPerPage) }) { it.toDomainOrNull() }
    }

    override suspend fun detail(orderId: String): AppResult<OrderDetail> = executeEnvelope(
        json,
        { api.detail(orderId) },
    ) { it.toDomainOrNull() }

    override suspend fun cancel(orderId: String): AppResult<CancelledOrder> {
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(
                AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"),
            )
        return idempotency.run(
            kind = "ORDER_CANCEL",
            scope = "user:${identity.userId}:$orderId",
            fingerprint = "cancel:$orderId",
            payload = json.encodeToString(PendingOperationPayload(orderId = orderId)),
        ) { key -> executeEnvelope(json, { api.cancel(orderId, key) }) { it.toDomain() } }
    }
}
