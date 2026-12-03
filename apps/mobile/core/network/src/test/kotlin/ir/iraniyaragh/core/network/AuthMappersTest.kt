package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.network.dto.NativeSessionDataDto
import ir.iraniyaragh.core.network.dto.PrincipalDto
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthMappersTest {
    @Test
    fun customerPrincipalWithStaffPermissionIsRejected() {
        val principal = PrincipalDto(
            userId = "fixture-user",
            sessionId = "fixture-session",
            authenticationLevel = "CUSTOMER_OTP",
            permissions = listOf("orders.read"),
            authenticatedAt = "2026-01-01T00:00:00Z",
            accessExpiresAt = "2026-01-01T00:10:00Z",
        )
        assertNull(principal.toDomain())
    }

    @Test
    fun nativeSessionWithCustomerLevelPrincipalIsAccepted() {
        val session = NativeSessionDataDto(
            accessToken = AccessToken("fixture-access-token"),
            tokenType = "Bearer",
            expiresInSeconds = 600,
            refreshToken = RefreshToken.generate(),
            refreshExpiresAt = "2026-01-08T00:00:00Z",
            principal = PrincipalDto(
                userId = "fixture-user",
                sessionId = "fixture-session",
                authenticationLevel = "CUSTOMER_OTP",
                permissions = emptyList(),
                authenticatedAt = "2026-01-01T00:00:00Z",
                accessExpiresAt = "2026-01-01T00:10:00Z",
            ),
        )
        assertNotNull(session.toDomain())
    }

    @Test
    fun staffMfaAuthenticationLevelIsRejectedForNativeSession() {
        val session = NativeSessionDataDto(
            accessToken = AccessToken("fixture-access-token"),
            tokenType = "Bearer",
            expiresInSeconds = 600,
            refreshToken = RefreshToken.generate(),
            refreshExpiresAt = "2026-01-08T00:00:00Z",
            principal = PrincipalDto(
                userId = "fixture-user",
                sessionId = "fixture-session",
                authenticationLevel = "STAFF_MFA",
                permissions = emptyList(),
                authenticatedAt = "2026-01-01T00:00:00Z",
                accessExpiresAt = "2026-01-01T00:10:00Z",
            ),
        )
        assertNull(session.toDomain())
    }
}
