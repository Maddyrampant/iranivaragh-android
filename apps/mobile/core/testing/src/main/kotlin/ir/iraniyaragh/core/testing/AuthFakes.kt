package ir.iraniyaragh.core.testing

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AuthRepository
import ir.iraniyaragh.core.model.CustomerPrincipal
import ir.iraniyaragh.core.model.CustomerSession
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.OtpChallenge
import ir.iraniyaragh.core.model.OtpCode
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

class FakeAuthRepository : AuthRepository {
    var otpResult: AppResult<OtpChallenge> = AppResult.Failure(ir.iraniyaragh.core.common.AppError(
        ir.iraniyaragh.core.common.AppErrorKind.UNKNOWN,
    ))
    var verifyResult: AppResult<NativeSession> = AppResult.Failure(ir.iraniyaragh.core.common.AppError(
        ir.iraniyaragh.core.common.AppErrorKind.UNKNOWN,
    ))
    var principalResult: AppResult<CustomerPrincipal>? = null
    var sessionsResult: AppResult<List<CustomerSession>> = AppResult.Success(emptyList())
    var deleteResult: AppResult<Unit> = AppResult.Success(Unit)
    var lastMobile: String? = null
    var lastOtpChallengeId: String? = null
    var lastLogoutToken: RefreshToken? = null

    override suspend fun requestOtp(mobile: String, instanceId: InstanceId): AppResult<OtpChallenge> {
        lastMobile = mobile
        return otpResult
    }

    override suspend fun verifyOtp(
        challengeId: String,
        code: OtpCode,
        deviceName: String,
        instanceId: InstanceId,
    ): AppResult<NativeSession> {
        lastOtpChallengeId = challengeId
        return verifyResult
    }

    override suspend fun refresh(refreshToken: RefreshToken, instanceId: InstanceId): AppResult<NativeSession> = verifyResult

    override suspend fun logout(refreshToken: RefreshToken, instanceId: InstanceId): AppResult<Unit> {
        lastLogoutToken = refreshToken
        return deleteResult
    }

    override suspend fun currentPrincipal(): AppResult<CustomerPrincipal> =
        principalResult ?: AppResult.Success(fakePrincipal())

    override suspend fun sessions(): AppResult<List<CustomerSession>> = sessionsResult

    override suspend fun deleteSession(sessionId: String): AppResult<Unit> = deleteResult
}

class FakeSessionManager : SessionManager {
    private val _sessionState = MutableStateFlow<SessionIdentity?>(null)
    override val sessionState = _sessionState.asStateFlow()
    var fixedInstanceId: InstanceId = InstanceId.generate()
    var lastEstablished: NativeSession? = null
    var signOutCount = 0
    var forgetCount = 0

    override fun getInstanceId(): InstanceId = fixedInstanceId

    override fun establish(session: NativeSession) {
        lastEstablished = session
        _sessionState.value = SessionIdentity(session.principal.userId, "fixture-generation")
    }

    override suspend fun signOut() {
        signOutCount += 1
        _sessionState.value = null
    }

    override fun forgetCurrentSession() {
        forgetCount += 1
        _sessionState.value = null
    }
}

fun fakePrincipal(): CustomerPrincipal = CustomerPrincipal(
    userId = "fixture-user",
    sessionId = "fixture-session",
    authenticatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    accessExpiresAt = Instant.parse("2026-01-01T00:10:00Z"),
)
