package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

interface AuthRepository {
    suspend fun requestOtp(mobile: String, instanceId: InstanceId): AppResult<OtpChallenge>
    suspend fun verifyOtp(
        challengeId: String,
        code: OtpCode,
        deviceName: String,
        instanceId: InstanceId,
    ): AppResult<NativeSession>

    suspend fun refresh(refreshToken: RefreshToken, instanceId: InstanceId): AppResult<NativeSession>
    suspend fun logout(refreshToken: RefreshToken, instanceId: InstanceId): AppResult<Unit>
    suspend fun currentPrincipal(): AppResult<CustomerPrincipal>
    suspend fun sessions(): AppResult<List<CustomerSession>>
    suspend fun deleteSession(sessionId: String): AppResult<Unit>
}

interface CustomerProfileRepository {
    suspend fun get(): AppResult<CustomerAccount>
    suspend fun initialize(): AppResult<CustomerAccount>
    suspend fun update(
        expectedVersion: Int,
        firstName: String?,
        lastName: String?,
        idempotencyKey: String,
    ): AppResult<CustomerAccount>

    suspend fun replaceAddresses(
        expectedVersion: Int,
        addresses: List<AddressDraft>,
        idempotencyKey: String,
    ): AppResult<CustomerAccount>
}

interface WishlistRepository {
    suspend fun get(owner: SessionIdentity): AppResult<List<WishlistItem>>
    suspend fun set(owner: SessionIdentity, slug: String, enabled: Boolean, idempotencyKey: String): AppResult<List<WishlistItem>>
    suspend fun merge(owner: SessionIdentity, slugs: List<String>, idempotencyKey: String): AppResult<List<WishlistItem>>
}

interface SessionManager : SessionStateProvider {
    fun getInstanceId(): InstanceId
    fun establish(session: NativeSession)
    suspend fun signOut()
    fun forgetCurrentSession()
}
