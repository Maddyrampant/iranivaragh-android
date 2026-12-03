package ir.iraniyaragh.core.common

sealed interface AppResult<out T> {
    data class Success<out T>(
        val data: T,
        val etag: String? = null,
        val notModified: Boolean = false,
        val partialFailure: AppError? = null,
    ) : AppResult<T>

    data class Failure(val error: AppError) : AppResult<Nothing>
}

enum class AppErrorKind {
    API,
    OFFLINE,
    TIMEOUT,
    RATE_LIMITED,
    UNAUTHORIZED,
    CONFLICT,
    VALIDATION,
    NOT_FOUND,
    UNKNOWN,
}

data class AppError(
    val kind: AppErrorKind,
    val code: String? = null,
    val message: String? = null,
    val requestId: String? = null,
    val statusCode: Int? = null,
    val retryAfterSeconds: Long? = null,
    val cause: Throwable? = null,
)

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data), etag, notModified, partialFailure)
    is AppResult.Failure -> this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data

class AppErrorException(val error: AppError) : Exception(error.message ?: error.code ?: error.kind.name)
