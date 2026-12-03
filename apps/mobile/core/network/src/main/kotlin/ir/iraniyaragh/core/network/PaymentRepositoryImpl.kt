package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.PaymentInitiation
import ir.iraniyaragh.core.model.PaymentOutcome
import ir.iraniyaragh.core.model.PaymentRepository
import ir.iraniyaragh.core.model.PaymentVerification
import ir.iraniyaragh.core.model.PendingOperationReconciler
import ir.iraniyaragh.core.model.ReconciliationScheduler
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(
    private val paymentApi: PaymentApi,
    private val callbackApi: PaymentCallbackApi,
    private val checkoutApi: CheckoutApi,
    private val orderApi: OrderApi,
    private val json: Json,
    private val sessionManager: SessionManager,
    private val idempotency: IdempotencyRunner,
    private val store: IdempotencyStore,
    private val scheduler: ReconciliationScheduler,
) : PaymentRepository, PendingOperationReconciler {
    override suspend fun initiate(orderId: String): AppResult<PaymentInitiation> {
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        val scope = "user:${identity.userId}:$orderId"
        return idempotency.run(
            kind = "PAYMENT_INITIATE",
            scope = scope,
            fingerprint = "pay:$orderId",
            payload = json.encodeToString(PendingOperationPayload(orderId = orderId)),
            call = { key -> executeEnvelope(json, { paymentApi.initiate(orderId, key) }) { it.toDomainOrNull() } },
            onSuccess = { key, payment ->
                store.updatePayload(
                    key,
                    json.encodeToString(
                        PendingOperationPayload(
                            orderId = orderId,
                            authority = payment.authority,
                            paymentId = payment.paymentId,
                            status = payment.status,
                            provider = payment.provider,
                            amount = payment.amount.amount.toString(),
                            currency = payment.amount.currency,
                            redirectUrl = payment.redirectUrl,
                        ),
                    ),
                )
            },
        )
    }

    override suspend fun lastInitiation(orderId: String): AppResult<PaymentInitiation?> {
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        val operation = store.find("PAYMENT_INITIATE", "user:${identity.userId}:$orderId")
            ?: return AppResult.Success(null)
        val payload = runCatching { json.decodeFromString<PendingOperationPayload>(operation.payload) }
            .getOrElse { return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION", cause = it)) }
        val amount = payload.amount?.toBigIntegerOrNull()
        if (
            payload.authority.isNullOrBlank() ||
            payload.paymentId.isNullOrBlank() ||
            payload.status.isNullOrBlank() ||
            payload.provider.isNullOrBlank() ||
            payload.currency.isNullOrBlank() ||
            payload.redirectUrl.isNullOrBlank() ||
            amount == null
        ) {
            return AppResult.Success(null)
        }
        return AppResult.Success(
            PaymentInitiation(
                payload.paymentId,
                payload.status,
                payload.provider,
                Money(amount, payload.currency),
                payload.authority,
                payload.redirectUrl,
            ),
        )
    }

    override suspend fun verify(authority: String, status: String?): AppResult<PaymentOutcome> {
        if (authority.isBlank()) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_AUTHORITY"))
        }
        val result = executeEnvelope(json, { callbackApi.verify(authority, status) }) { it.toDomainOrNull() }
        return when (result) {
            is AppResult.Success -> {
                val outcome = result.data.toPaymentOutcome()
                if (outcome is PaymentOutcome.Uncertain) scheduler.enqueue()
                AppResult.Success(outcome)
            }

            is AppResult.Failure -> {
                if (result.error.isUncertain()) scheduler.enqueue()
                AppResult.Success(
                    PaymentOutcome.Uncertain(
                        paymentId = null,
                        authority = authority,
                        orderId = null,
                        error = result.error,
                    ),
                )
            }
        }
    }

    override suspend fun reconcile(operation: IdempotencyOperation): AppResult<Unit> {
        val payload = runCatching { json.decodeFromString<PendingOperationPayload>(operation.payload) }
            .getOrElse { return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION", cause = it as? SerializationException)) }
        return when (operation.kind) {
            "PAYMENT_INITIATE" -> reconcilePayment(payload.authority)
            "CHECKOUT_CREATE" -> reconcileCheckout(operation.key, payload)
            "ORDER_CANCEL" -> reconcileCancel(operation.key, payload.orderId)
            else -> AppResult.Success(Unit)
        }
    }

    private suspend fun reconcilePayment(authority: String?): AppResult<Unit> {
        if (authority.isNullOrBlank()) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_AUTHORITY"))
        }
        return when (val result = verify(authority, null)) {
            is AppResult.Failure -> AppResult.Failure(result.error)
            is AppResult.Success -> when (result.data) {
                is PaymentOutcome.Uncertain -> AppResult.Failure((result.data as PaymentOutcome.Uncertain).error)
                else -> AppResult.Success(Unit)
            }
        }
    }

    private suspend fun reconcileCheckout(
        key: String,
        payload: PendingOperationPayload,
    ): AppResult<Unit> {
        val address = payload.address?.toDomain()
            ?: return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION"))
        val quoteId = payload.shippingQuoteId
            ?: return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION"))
        val result = executeEnvelope(
            json,
            { checkoutApi.create(key, ir.iraniyaragh.core.network.dto.CheckoutRequestDto(address.toDto(), quoteId)) },
        ) { it.toDomainOrNull() }
        return when (result) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> AppResult.Failure(result.error)
        }
    }

    private suspend fun reconcileCancel(key: String, orderId: String?): AppResult<Unit> {
        if (orderId.isNullOrBlank()) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION"))
        }
        return when (val result = executeEnvelope(json, { orderApi.cancel(orderId, key) }) { it.toDomain() }) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> AppResult.Failure(result.error)
        }
    }

    private fun PaymentVerification.toPaymentOutcome(): PaymentOutcome = when (outcome) {
        "VERIFIED" -> PaymentOutcome.Paid(this)
        "REPLAY" -> PaymentOutcome.Replayed(this)
        "VERIFIED_AFTER_CANCELLED" -> PaymentOutcome.VerifiedAfterCancellation(this)
        "NOT_PAID" -> PaymentOutcome.NotPaid(this)
        "ACCEPTED_UNCONFIRMED" -> PaymentOutcome.Uncertain(
            paymentId = paymentId,
            authority = authority,
            orderId = orderId,
            error = paymentUncertainError("ACCEPTED_UNCONFIRMED", "Payment is not yet confirmed"),
        )
        else -> PaymentOutcome.Uncertain(
            paymentId = paymentId,
            authority = authority,
            orderId = orderId,
            error = paymentUncertainError("UNKNOWN_PAYMENT_OUTCOME", "Unknown payment outcome"),
        )
    }

}
