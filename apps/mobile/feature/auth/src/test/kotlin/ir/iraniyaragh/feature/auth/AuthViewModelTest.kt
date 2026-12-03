package ir.iraniyaragh.feature.auth

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.CustomerSession
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.OtpChallenge
import ir.iraniyaragh.core.model.OtpDeliveryStatus
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.testing.FakeAuthRepository
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.fakePrincipal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rejectsInvalidMobileWithoutNetworkCall() = runTest(dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository, FakeSessionManager())
        viewModel.onMobileChange("123")
        viewModel.requestOtp()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(AUTH_ERROR_INVALID_MOBILE, viewModel.state.value.error?.code)
        assertNull(repository.lastMobile)
    }

    @Test
    fun requestsOtpWithNormalizedMobileAndInstanceId() = runTest(dispatcher) {
        val repository = FakeAuthRepository().apply {
            otpResult = AppResult.Success(
                OtpChallenge("challenge-1", deliveryStatus = OtpDeliveryStatus.ACCEPTED),
            )
        }
        val sessionManager = FakeSessionManager()
        val viewModel = AuthViewModel(repository, sessionManager)
        viewModel.onMobileChange("۰۹۱۲۳۴۵۶۷۸۹")
        viewModel.requestOtp()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("+989123456789", repository.lastMobile)
        assertEquals("challenge-1", viewModel.state.value.challengeId)
        assertEquals(OtpDeliveryStatus.ACCEPTED, viewModel.state.value.deliveryStatus)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun verifiesOtpAndEstablishesSession() = runTest(dispatcher) {
        val session = fixtureSession()
        val repository = FakeAuthRepository().apply {
            otpResult = AppResult.Success(
                OtpChallenge("challenge-1", deliveryStatus = OtpDeliveryStatus.ACCEPTED),
            )
            verifyResult = AppResult.Success(session)
        }
        val sessionManager = FakeSessionManager()
        val viewModel = AuthViewModel(repository, sessionManager)
        viewModel.onMobileChange("09123456789")
        viewModel.requestOtp()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onCodeChange("123456")
        viewModel.verifyOtp()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("challenge-1", repository.lastOtpChallengeId)
        assertEquals(session, sessionManager.lastEstablished)
        assertEquals(true, viewModel.state.value.isSignedIn)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun failedVerificationDoesNotEstablishSession() = runTest(dispatcher) {
        val repository = FakeAuthRepository().apply {
            otpResult = AppResult.Success(
                OtpChallenge("challenge-1", deliveryStatus = OtpDeliveryStatus.UNKNOWN_RESULT),
            )
            verifyResult = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_CHALLENGE_INVALID"))
        }
        val sessionManager = FakeSessionManager()
        val viewModel = AuthViewModel(repository, sessionManager)
        viewModel.onMobileChange("09123456789")
        viewModel.requestOtp()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onCodeChange("000000")
        viewModel.verifyOtp()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("AUTH_CHALLENGE_INVALID", viewModel.state.value.error?.code)
        assertNull(sessionManager.lastEstablished)
        assertFalse(viewModel.state.value.isSignedIn)
    }

    @Test
    fun revokingCurrentSessionForgetsIt() = runTest(dispatcher) {
        val current = CustomerSession(
            sessionId = "session-1",
            current = true,
            deviceName = "Android",
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
            lastUsedAt = null,
            expiresAt = Instant.parse("2026-01-02T00:00:00Z"),
        )
        val repository = FakeAuthRepository().apply {
            sessionsResult = AppResult.Success(listOf(current))
        }
        val sessionManager = FakeSessionManager()
        val viewModel = SessionsViewModel(repository, sessionManager)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.revoke(current)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, sessionManager.forgetCount)
        assertEquals(true, viewModel.state.value.currentSessionRevoked)
        assertEquals(emptyList<CustomerSession>(), viewModel.state.value.sessions)
    }

    private fun fixtureSession(): NativeSession = NativeSession(
        accessToken = AccessToken("fixture-access-token"),
        refreshToken = RefreshToken("fixture-refresh-token"),
        refreshExpiresAt = Instant.parse("2026-01-08T00:00:00Z"),
        principal = fakePrincipal(),
    )
}
