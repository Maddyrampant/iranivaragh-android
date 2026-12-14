package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AuthRepository
import ir.iraniyaragh.core.model.CustomerProfileRepository
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.CustomerSession
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NATIVE_CLIENT
import ir.iraniyaragh.core.model.OtpCode
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.model.WishlistRepository
import ir.iraniyaragh.core.network.dto.CustomerUpdateRequestDto
import ir.iraniyaragh.core.network.dto.CustomerAddressesRequestDto
import ir.iraniyaragh.core.network.dto.NativeCredentialsDto
import ir.iraniyaragh.core.network.dto.OtpRequestDto
import ir.iraniyaragh.core.network.dto.OtpVerifyRequestDto
import ir.iraniyaragh.core.network.dto.SessionDto
import ir.iraniyaragh.core.network.dto.WishlistItemDto
import ir.iraniyaragh.core.network.dto.WishlistMergeRequestDto
import ir.iraniyaragh.core.network.dto.WishlistSetRequestDto
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @Named("native") private val nativeApi: AuthApi,
    @Named("protected") private val protectedApi: AuthApi,
    private val json: Json,
) : AuthRepository {
    override suspend fun requestOtp(mobile: String, instanceId: InstanceId) = executeEnvelope(
        json = json,
        call = { nativeApi.requestOtp(OtpRequestDto(mobile, NATIVE_CLIENT, instanceId)) },
        transform = { it.toDomain() },
    )

    override suspend fun verifyOtp(
        challengeId: String,
        code: OtpCode,
        deviceName: String,
        instanceId: InstanceId,
    ) = executeEnvelope(
        json = json,
        call = {
            nativeApi.verifyOtp(
                OtpVerifyRequestDto(
                    challengeId = challengeId,
                    code = code,
                    deviceName = deviceName,
                    client = NATIVE_CLIENT,
                    instanceId = instanceId,
                ),
            )
        },
        transform = { it.toDomain() },
    )

    override suspend fun refresh(refreshToken: RefreshToken, instanceId: InstanceId) = executeEnvelope(
        json = json,
        call = { nativeApi.refresh(NativeCredentialsDto(refreshToken, instanceId)) },
        transform = { it.toDomain() },
    )

    override suspend fun logout(refreshToken: RefreshToken, instanceId: InstanceId): AppResult<Unit> =
        executeEnvelope(
            json = json,
            call = { nativeApi.logout(NativeCredentialsDto(refreshToken, instanceId)) },
            transform = { Unit },
        )

    override suspend fun currentPrincipal() = executeEnvelope(
        json = json,
        call = { protectedApi.me() },
        transform = { it.principal.toDomain() },
    )

    override suspend fun sessions(): AppResult<List<CustomerSession>> = executeEnvelope(
        json = json,
        call = { protectedApi.sessions() },
        transform = { it.toDomain() },
    )

    override suspend fun deleteSession(sessionId: String): AppResult<Unit> = executeEnvelope(
        json = json,
        call = { protectedApi.deleteSession(sessionId) },
        transform = { Unit },
    )
}

@Singleton
class CustomerProfileRepositoryImpl @Inject constructor(
    private val api: CustomerProfileApi,
    private val json: Json,
) : CustomerProfileRepository {
    override suspend fun get() = executeEnvelope(
        json = json,
        call = { api.get() },
        transform = { it.account.toDomain() },
    )

    override suspend fun initialize() = executeEnvelope(
        json = json,
        call = { api.initialize() },
        transform = { it.account.toDomain() },
    )

    override suspend fun update(
        expectedVersion: Int,
        firstName: String?,
        lastName: String?,
        idempotencyKey: String,
    ) = executeEnvelope(
        json = json,
        call = {
            api.update(
                idempotencyKey = idempotencyKey,
                body = CustomerUpdateRequestDto(expectedVersion, firstName, lastName),
            )
        },
        transform = { it.account.toDomain() },
    )

    override suspend fun replaceAddresses(
        expectedVersion: Int,
        addresses: List<ir.iraniyaragh.core.model.AddressDraft>,
        idempotencyKey: String,
    ) = executeEnvelope(
        json = json,
        call = {
            api.replaceAddresses(
                idempotencyKey = idempotencyKey,
                body = CustomerAddressesRequestDto(
                    expectedVersion = expectedVersion,
                    addresses = addresses.map { address -> address.toDto() },
                ),
            )
        },
        transform = { it.account.toDomain() },
    )
}

@Singleton
class WishlistRepositoryImpl @Inject constructor(
    private val api: WishlistApi,
    private val json: Json,
    private val sessionManager: SessionManager,
) : WishlistRepository {
    override suspend fun get(owner: SessionIdentity) = scoped(owner) {
        executeEnvelope(json, { api.list(owner) }) { it.toDomain() }
    }

    override suspend fun set(owner: SessionIdentity, slug: String, enabled: Boolean, idempotencyKey: String) = scoped(owner) {
        executeEnvelope(json, { api.set(idempotencyKey, WishlistSetRequestDto(slug, enabled), owner) }) { it.toDomain() }
    }

    override suspend fun merge(owner: SessionIdentity, slugs: List<String>, idempotencyKey: String) = scoped(owner) {
        executeEnvelope(json, { api.merge(idempotencyKey, WishlistMergeRequestDto(slugs), owner) }) { it.toDomain() }
    }

    private suspend fun scoped(
        owner: SessionIdentity,
        call: suspend () -> AppResult<List<WishlistItem>>,
    ): AppResult<List<WishlistItem>> {
        fun sessionChanged() = AppResult.Failure(
            AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"),
        )
        if (sessionManager.sessionState.value != owner) return sessionChanged()
        val result = call()
        return if (sessionManager.sessionState.value == owner) result else sessionChanged()
    }
}
