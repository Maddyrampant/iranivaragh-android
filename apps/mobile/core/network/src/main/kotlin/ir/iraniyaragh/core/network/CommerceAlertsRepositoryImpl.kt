package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CommerceAlertAvailability
import ir.iraniyaragh.core.model.CommerceAlertPreferences
import ir.iraniyaragh.core.model.CommerceAlertsRepository
import ir.iraniyaragh.core.model.CommerceWatch
import ir.iraniyaragh.core.model.CommerceWatchKind
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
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
import retrofit2.http.Path

interface CommerceAlertsApi {
    @GET("notifications/commerce")
    @Headers("Cache-Control: no-store")
    suspend fun preferences(): Response<ApiEnvelope<CommerceAlertEnvelopeDto>>

    @GET("notifications/campaigns/me")
    @Headers("Cache-Control: no-store")
    suspend fun campaignConsent(): Response<ApiEnvelope<CommerceAlertToggleDto>>

    @PUT("notifications/campaigns/me")
    @Headers("Cache-Control: no-store")
    suspend fun setCampaignConsent(
        @Header("Idempotency-Key") key: String, @Body body: CommerceAlertToggleDto,
    ): Response<ApiEnvelope<CommerceAlertToggleDto>>

    @PUT("notifications/commerce/cart")
    @Headers("Cache-Control: no-store")
    suspend fun cart(
        @Header("Idempotency-Key") key: String, @Body body: CommerceAlertToggleDto,
    ): Response<ApiEnvelope<CommerceAlertEnvelopeDto>>

    @PUT("notifications/commerce/watch/{variantId}")
    @Headers("Cache-Control: no-store")
    suspend fun watch(
        @Path("variantId") variantId: String, @Header("Idempotency-Key") key: String, @Body body: CommerceWatchToggleDto,
    ): Response<ApiEnvelope<CommerceAlertEnvelopeDto>>
}

@Serializable data class CommerceAlertToggleDto(val enabled: Boolean)
@Serializable data class CommerceWatchToggleDto(val kind: String, val enabled: Boolean)
@Serializable data class CommerceWatchDto(val variantId: String, val kind: String)
@Serializable data class CommerceAlertAvailabilityDto(val stock: Boolean, val price: Boolean, val cart: Boolean)
@Serializable data class CommerceAlertPrefsDto(
    val enabled: CommerceAlertAvailabilityDto, val cart: Boolean, val watches: List<CommerceWatchDto>,
)
@Serializable data class CommerceAlertEnvelopeDto(val preferences: CommerceAlertPrefsDto)

internal const val COMMERCE_ALERT_SETTING_KIND = "COMMERCE_ALERT_SETTING"
private val watchVariantId = Regex("[A-Za-z0-9_-]{1,191}")

class CommerceAlertsRepositoryImpl @Inject constructor(
    private val api: CommerceAlertsApi,
    private val json: Json,
    private val sessions: SessionManager,
    private val operations: IdempotencyStore,
) : CommerceAlertsRepository {
    private val lock = Mutex()

    override suspend fun preferences(): AppResult<CommerceAlertPreferences> {
        val session = sessions.sessionState.value ?: return signedOut()
        val result = executeEnvelope(json, { api.preferences() }) { it.preferences.toDomainOrNull() }
        return if (sessions.sessionState.value == session) result else signedOut()
    }

    override suspend fun campaignConsent(): AppResult<Boolean> {
        val session = sessions.sessionState.value ?: return signedOut()
        val result = executeEnvelope(json, { api.campaignConsent() }) { it.enabled }
        return if (sessions.sessionState.value == session) result else signedOut()
    }

    override suspend fun setCampaignConsent(enabled: Boolean): AppResult<Boolean> =
        change("inbox-campaign-consent", enabled) { key ->
            executeEnvelope(json, { api.setCampaignConsent(key, CommerceAlertToggleDto(enabled)) }) { dto ->
                dto.enabled.takeIf { it == enabled }
            }
        }

    override suspend fun setCart(enabled: Boolean): AppResult<CommerceAlertPreferences> =
        change("cart", enabled) { key ->
            executeEnvelope(json, { api.cart(key, CommerceAlertToggleDto(enabled)) }) { dto ->
                dto.preferences.toDomainOrNull()?.takeIf { it.cart == enabled }
            }
        }

    override suspend fun setWatch(variantId: String, kind: CommerceWatchKind, enabled: Boolean): AppResult<CommerceAlertPreferences> {
        if (!watchVariantId.matches(variantId)) return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_VARIANT"))
        return change("${kind.name}:$variantId", enabled) { key ->
            executeEnvelope(json, { api.watch(variantId, key, CommerceWatchToggleDto(kind.name, enabled)) }) { dto ->
                dto.preferences.toDomainOrNull()?.takeIf { it.watches(variantId, kind) == enabled }
            }
        }
    }

    private suspend fun <T> change(
        scope: String, enabled: Boolean, send: suspend (String) -> AppResult<T>,
    ): AppResult<T> {
        val session = sessions.sessionState.value ?: return signedOut()
        return lock.withLock {
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val scopeBase = "user:${session.userId}:$scope"
            // A previous uncertain opt-in must not prevent a deliberate opt-out.
            val command = operations.reserve(COMMERCE_ALERT_SETTING_KIND, "$scopeBase:$enabled", "$scope:$enabled", "{}")
            operations.recordAttempt(command.key)
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val result = send(command.key)
            when (result) {
                is AppResult.Success -> {
                    operations.markSucceeded(command.key)
                    operations.find(COMMERCE_ALERT_SETTING_KIND, "$scopeBase:${!enabled}")
                        ?.takeIf { it.state == IdempotencyOperationState.PENDING }
                        ?.let { operations.markFailed(it.key, "SUPERSEDED_BY_CONFIRMED_PREFERENCE") }
                }
                is AppResult.Failure -> {
                    if (!result.error.isUncertain() && result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                        operations.markFailed(command.key, result.error.asLabel())
                    }
                }
            }
            if (sessions.sessionState.value == session) result else signedOut()
        }
    }

    private fun signedOut() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
}

internal fun CommerceAlertPrefsDto.toDomainOrNull(): CommerceAlertPreferences? {
    if (watches.size > 60) return null
    val rows = watches.map {
        if (!watchVariantId.matches(it.variantId)) return null
        val kind = CommerceWatchKind.entries.firstOrNull { kind -> kind.name == it.kind } ?: return null
        CommerceWatch(it.variantId, kind)
    }.toSet()
    if (rows.size != watches.size) return null
    return CommerceAlertPreferences(CommerceAlertAvailability(enabled.stock, enabled.price, enabled.cart), cart, rows)
}
