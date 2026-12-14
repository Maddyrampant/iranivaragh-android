package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CustomerTradeAccount
import ir.iraniyaragh.core.model.CustomerTradeRepository
import ir.iraniyaragh.core.model.CustomerTradeStatus
import ir.iraniyaragh.core.model.CustomerTradeView
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import java.security.MessageDigest
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PUT

interface CustomerTradeApi {
    @GET("customers/me/trade")
    @Headers("Cache-Control: no-store")
    suspend fun account(): Response<ApiEnvelope<CustomerTradeEnvelopeDto>>

    @PUT("customers/me/trade")
    @Headers("Cache-Control: no-store")
    suspend fun submit(
        @Header("Idempotency-Key") key: String,
        @Body application: CustomerTradeApplicationDto,
    ): Response<ApiEnvelope<CustomerTradeEnvelopeDto>>
}

@Serializable data class CustomerTradeEnvelopeDto(val trade: CustomerTradeAccountDto?)
@Serializable data class CustomerTradeAccountDto(
    val businessName: String,
    val status: String,
    val version: Int,
    val submittedAt: String,
    val reviewedAt: String?,
)
@Serializable data class CustomerTradeApplicationDto(val businessName: String, val expectedVersion: Int)

internal const val CUSTOMER_TRADE_APPLY_KIND = "CUSTOMER_TRADE_APPLY"

class CustomerTradeRepositoryImpl @Inject constructor(
    private val api: CustomerTradeApi,
    private val json: Json,
    private val sessions: SessionManager,
    private val operations: IdempotencyStore,
) : CustomerTradeRepository {
    private val writes = Mutex()

    override suspend fun account(): AppResult<CustomerTradeView> {
        val session = sessions.sessionState.value ?: return signedOut()
        val result = executeEnvelope(json, { api.account() }) { it.toDomainOrNull() }
        return if (sessions.sessionState.value == session) result else signedOut()
    }

    override suspend fun apply(businessName: String, expectedVersion: Int): AppResult<CustomerTradeAccount> {
        val name = checkedBusinessName(businessName)
        if (name == null || expectedVersion !in 0 until Int.MAX_VALUE) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_BUSINESS_NAME"))
        }
        val session = sessions.sessionState.value ?: return signedOut()
        val hash = MessageDigest.getInstance("SHA-256").digest("$expectedVersion:$name".encodeToByteArray())
            .joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 0xff) }
        return writes.withLock {
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val operation = operations.reserve(CUSTOMER_TRADE_APPLY_KIND, "user:${session.userId}:$hash", hash, "{}")
            operations.recordAttempt(operation.key)
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val result = executeEnvelope(json, { api.submit(operation.key, CustomerTradeApplicationDto(name, expectedVersion)) }) {
                it.trade?.toDomainOrNull()?.takeIf { account ->
                    account.businessName == name && account.status == CustomerTradeStatus.PENDING &&
                        account.version == expectedVersion + 1
                }
            }
            when (result) {
                is AppResult.Success -> operations.markSucceeded(operation.key)
                is AppResult.Failure -> {
                    if (!result.error.isUncertain() && result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                        operations.markFailed(operation.key, result.error.asLabel())
                    }
                }
            }
            if (sessions.sessionState.value == session) result else signedOut()
        }
    }

    private fun signedOut() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
}

internal fun checkedBusinessName(value: String): String? =
    value.trim().takeIf { it.length in 1..120 && it.none(Char::isISOControl) }

internal fun CustomerTradeEnvelopeDto.toDomainOrNull(): CustomerTradeView? =
    if (trade == null) CustomerTradeView(null) else trade.toDomainOrNull()?.let(::CustomerTradeView)

internal fun CustomerTradeAccountDto.toDomainOrNull(): CustomerTradeAccount? {
    val name = checkedBusinessName(businessName) ?: return null
    if (version < 1) return null
    val type = CustomerTradeStatus.entries.firstOrNull { it.name == status } ?: return null
    val submitted = runCatching { Instant.parse(submittedAt) }.getOrNull() ?: return null
    val reviewed = reviewedAt?.let { runCatching { Instant.parse(it) }.getOrNull() ?: return null }
    if ((type == CustomerTradeStatus.PENDING) != (reviewed == null) || (reviewed != null && reviewed < submitted)) return null
    return CustomerTradeAccount(name, type, version, submitted, reviewed)
}
