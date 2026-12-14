package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.network.dto.ApiFailureDto
import java.time.Duration
import java.time.Instant
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response

object ApiErrors {
    fun from(throwable: Throwable): AppError = when (throwable) {
        is CartSessionChangedException -> AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID")
        is SocketTimeoutException -> AppError(AppErrorKind.TIMEOUT, cause = throwable)
        is IOException -> AppError(AppErrorKind.OFFLINE, cause = throwable)
        is SerializationException -> AppError(AppErrorKind.VALIDATION, code = "AUTH_CONTRACT_VIOLATION", cause = throwable)
        else -> AppError(AppErrorKind.UNKNOWN, cause = throwable)
    }

    fun from(response: Response<*>, json: Json): AppError {
        val raw = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
        val failure = runCatching { json.decodeFromString<ApiFailureDto>(raw) }.getOrNull()
        val code = failure?.code
        val kind = when {
            response.code() == 429 || code == "RATE_LIMITED" -> AppErrorKind.RATE_LIMITED
            response.code() == 401 || response.code() == 403 ||
                code == "UNAUTHORIZED" || code == "AUTH_SESSION_INVALID" ||
                code == "AUTH_SESSION_REPLAYED" || code == "AUTH_CSRF_INVALID" -> AppErrorKind.UNAUTHORIZED

            code == "VALIDATION_ERROR" || code == "INVALID_REQUEST" ||
                code == "AUTH_CHALLENGE_INVALID" || code == "AUTH_CHALLENGE_EXPIRED" ||
                code?.startsWith("COUPON_") == true || code == "CART_QUANTITY_INVALID" -> AppErrorKind.VALIDATION

            code == "NOT_FOUND" || response.code() == 404 || code == "ORDER_NOT_FOUND" ||
                code == "SKU_NOT_FOUND" -> AppErrorKind.NOT_FOUND

            response.code() == 409 || response.code() == 422 || code == "CONFLICT" ||
                code == "QUOTE_CHANGED" || code == "SHIPPING_QUOTE_CHANGED" ||
                code == "INSUFFICIENT_STOCK" || code == "CART_LINE_LIMIT_EXCEEDED" ||
                code == "SKU_NOT_SELLABLE" || code == "CUSTOMER_ACCOUNT_REQUIRED" ||
                code == "CUSTOMER_ACCOUNT_LINK_REQUIRED" || code == "ORDER_STATE_CONFLICT" ||
                code == "STALE_VERSION" || code == "IDEMPOTENCY_CONFLICT" -> AppErrorKind.CONFLICT

            response.code() >= 500 -> AppErrorKind.API

            else -> AppErrorKind.API
        }
        return AppError(
            kind = kind,
            code = code,
            message = failure?.message,
            requestId = failure?.requestId,
            statusCode = failure?.statusCode ?: response.code(),
            retryAfterSeconds = retryAfterSeconds(response),
        )
    }

    fun retryAfterSeconds(response: Response<*>): Long? {
        val value = response.headers()["Retry-After"] ?: return null
        val bounded = value.toLongOrNull()?.let { it.coerceIn(0, 3600) }
            ?: runCatching { Instant.parse(value) }.getOrNull()
                ?.let { Duration.between(Instant.now(), it).seconds.coerceIn(0, 3600) }
        return bounded
    }
}
