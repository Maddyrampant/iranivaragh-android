package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.Response

internal suspend fun <T, R> executeEnvelope(
    json: Json,
    call: suspend () -> Response<ApiEnvelope<T>>,
    transform: (T) -> R?,
): AppResult<R> = try {
    val response = call()
    if (!response.isSuccessful) {
        AppResult.Failure(ApiErrors.from(response, json))
    } else {
        val data = response.body()?.data
        val mapped = data?.let(transform)
        if (mapped == null) {
            AppResult.Failure(contractViolation())
        } else {
            AppResult.Success(
                data = mapped,
                etag = response.headers()["ETag"],
                notModified = response.code() == 304,
            )
        }
    }
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    AppResult.Failure(ApiErrors.from(error))
}

internal suspend fun <T, R> executeBody(
    json: Json,
    call: suspend () -> Response<T>,
    transform: (T) -> R,
): AppResult<R> = try {
    val response = call()
    if (!response.isSuccessful) {
        AppResult.Failure(ApiErrors.from(response, json))
    } else {
        val data = response.body()
        if (data == null) {
            AppResult.Failure(contractViolation())
        } else {
            AppResult.Success(data = transform(data))
        }
    }
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    AppResult.Failure(ApiErrors.from(error))
}

internal suspend fun executeVoid(
    json: Json,
    call: suspend () -> Response<Unit>,
): AppResult<Unit> = try {
    val response = call()
    if (response.isSuccessful) {
        AppResult.Success(Unit)
    } else {
        AppResult.Failure(ApiErrors.from(response, json))
    }
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    AppResult.Failure(ApiErrors.from(error))
}

private fun contractViolation(): AppError = AppError(
    kind = AppErrorKind.VALIDATION,
    code = "CONTRACT_VIOLATION",
    message = "Unexpected response contract",
)
