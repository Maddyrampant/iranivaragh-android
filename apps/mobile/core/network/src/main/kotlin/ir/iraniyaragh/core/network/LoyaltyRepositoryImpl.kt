package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.LoyaltyAccount
import ir.iraniyaragh.core.model.LoyaltyEntry
import ir.iraniyaragh.core.model.LoyaltyEntryKind
import ir.iraniyaragh.core.model.LoyaltyRepository
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import java.math.BigInteger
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
import retrofit2.http.POST

interface LoyaltyApi {
    @GET("loyalty/me")
    @Headers("Cache-Control: no-store")
    suspend fun account(): Response<ApiEnvelope<LoyaltyAccountDto>>

    @POST("loyalty/me/invite")
    @Headers("Cache-Control: no-store")
    suspend fun invite(@Header("Idempotency-Key") key: String): Response<ApiEnvelope<LoyaltyInviteDto>>

    @POST("loyalty/me/referral")
    @Headers("Cache-Control: no-store")
    suspend fun referral(
        @Header("Idempotency-Key") key: String,
        @Body body: LoyaltyReferralInputDto,
    ): Response<ApiEnvelope<LoyaltyReferralDto>>
}

@Serializable data class LoyaltyRulesDto(val purchaseUnitIrr: String?, val referralBonus: Int?, val referralFloorIrr: String?)
@Serializable data class LoyaltyEntryDto(val id: String, val kind: String, val points: String, val createdAt: String)
@Serializable data class LoyaltyAccountDto(
    val rules: LoyaltyRulesDto,
    val balance: String,
    val inviteCode: String?,
    val referralRegistered: Boolean,
    val recent: List<LoyaltyEntryDto>,
)
@Serializable data class LoyaltyInviteDto(val code: String)
@Serializable data class LoyaltyReferralInputDto(val code: String)
@Serializable data class LoyaltyReferralDto(val registered: Boolean)

internal const val LOYALTY_INVITE_KIND = "LOYALTY_INVITE"
internal const val LOYALTY_REFERRAL_KIND = "LOYALTY_REFERRAL"
private val loyaltyCode = Regex("[a-f0-9]{32}")
private val signedInteger = Regex("-?[0-9]{1,39}")
private val positiveIrr = Regex("[1-9][0-9]{0,18}")

class LoyaltyRepositoryImpl @Inject constructor(
    private val api: LoyaltyApi,
    private val json: Json,
    private val sessions: SessionManager,
    private val pending: IdempotencyStore,
) : LoyaltyRepository {
    private val mutationLock = Mutex()

    override suspend fun account(): AppResult<LoyaltyAccount> {
        val session = sessions.sessionState.value ?: return signedOut()
        val result = executeEnvelope(json, { api.account() }) { it.toDomainOrNull() }
        return if (sessions.sessionState.value != session) signedOut() else result
    }

    override suspend fun createInvite(): AppResult<String> = mutate(LOYALTY_INVITE_KIND, "invite") { key ->
        executeEnvelope(json, { api.invite(key) }) { it.code.takeIf(loyaltyCode::matches) }
    }

    override suspend fun registerReferral(code: String): AppResult<Unit> {
        val clean = code.trim().lowercase(java.util.Locale.ROOT)
        if (!loyaltyCode.matches(clean)) return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REFERRAL_CODE"))
        // The code is meant to be shared, but it does not need to be persisted in plain text.
        val fingerprint = java.security.MessageDigest.getInstance("SHA-256").digest(clean.toByteArray())
            .joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 0xff) }
        return mutate(LOYALTY_REFERRAL_KIND, fingerprint) { key ->
            executeEnvelope(json, { api.referral(key, LoyaltyReferralInputDto(clean)) }) {
                Unit.takeIf { _ -> it.registered }
            }
        }
    }

    private suspend fun <T> mutate(
        kind: String,
        fingerprint: String,
        send: suspend (String) -> AppResult<T>,
    ): AppResult<T> {
        val identity = sessions.sessionState.value ?: return signedOut()
        return mutationLock.withLock {
            if (sessions.sessionState.value != identity) return@withLock signedOut()
            val operation = pending.reserve(kind, "user:${identity.userId}:$fingerprint", fingerprint, "{}")
            pending.recordAttempt(operation.key)
            if (sessions.sessionState.value != identity) return@withLock signedOut()
            val result = send(operation.key)
            when (result) {
                is AppResult.Success -> pending.markSucceeded(operation.key)
                is AppResult.Failure -> if (!result.error.isUncertain() &&
                    result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                    pending.markFailed(operation.key, result.error.asLabel())
                }
            }
            if (sessions.sessionState.value != identity) signedOut() else result
        }
    }

    private fun signedOut() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
}

internal fun LoyaltyAccountDto.toDomainOrNull(): LoyaltyAccount? {
    val total = balance.takeIf(signedInteger::matches)?.toBigIntegerOrNull() ?: return null
    if (inviteCode != null && !loyaltyCode.matches(inviteCode)) return null
    val unit = rules.purchaseUnitIrr?.let { it.takeIf(positiveIrr::matches)?.toBigIntegerOrNull() ?: return null }
    val floor = rules.referralFloorIrr?.let { it.takeIf(positiveIrr::matches)?.toBigIntegerOrNull() ?: return null }
    val bonus = rules.referralBonus
    if ((floor == null) != (bonus == null) || (bonus != null && bonus <= 0)) return null
    if (recent.size > 30 || recent.map { it.id }.distinct().size != recent.size) return null
    val history = recent.map { entry ->
        if (entry.id.isBlank()) return null
        val kind = LoyaltyEntryKind.entries.firstOrNull { it.name == entry.kind } ?: return null
        val points: BigInteger = entry.points.takeIf(signedInteger::matches)?.toBigIntegerOrNull() ?: return null
        val date = runCatching { Instant.parse(entry.createdAt) }.getOrNull() ?: return null
        LoyaltyEntry(entry.id, kind, points, date)
    }
    return LoyaltyAccount(unit, floor, bonus, total, inviteCode, referralRegistered, history)
}
