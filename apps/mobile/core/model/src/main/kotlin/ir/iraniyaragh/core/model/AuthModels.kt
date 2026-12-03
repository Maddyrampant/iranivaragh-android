package ir.iraniyaragh.core.model

import java.time.Instant

const val NATIVE_CLIENT = "CUSTOMER_NATIVE_ANDROID"
const val ACCESS_TOKEN_TTL_SECONDS = 600
const val OTP_CHALLENGE_TTL_SECONDS = 300
const val OTP_RESEND_AFTER_SECONDS = 60

enum class OtpDeliveryStatus { ACCEPTED, UNKNOWN_RESULT }

data class OtpChallenge(
    val challengeId: String,
    val expiresInSeconds: Int = OTP_CHALLENGE_TTL_SECONDS,
    val resendAfterSeconds: Int = OTP_RESEND_AFTER_SECONDS,
    val deliveryStatus: OtpDeliveryStatus,
)

data class CustomerPrincipal(
    val userId: String,
    val sessionId: String,
    val authenticatedAt: Instant,
    val accessExpiresAt: Instant,
)

class NativeSession(
    val accessToken: AccessToken,
    val refreshToken: RefreshToken,
    val refreshExpiresAt: Instant,
    val principal: CustomerPrincipal,
) {
    val expiresInSeconds: Int = ACCESS_TOKEN_TTL_SECONDS

    override fun toString(): String = "NativeSession(accessToken=REDACTED, refreshToken=REDACTED, " +
        "refreshExpiresAt=$refreshExpiresAt, principal=$principal)"

    override fun equals(other: Any?): Boolean = other is NativeSession &&
        accessToken == other.accessToken &&
        refreshToken == other.refreshToken &&
        refreshExpiresAt == other.refreshExpiresAt &&
        principal == other.principal

    override fun hashCode(): Int {
        var result = accessToken.hashCode()
        result = 31 * result + refreshToken.hashCode()
        result = 31 * result + refreshExpiresAt.hashCode()
        result = 31 * result + principal.hashCode()
        return result
    }
}

data class CustomerSession(
    val sessionId: String,
    val current: Boolean,
    val deviceName: String?,
    val createdAt: Instant,
    val lastUsedAt: Instant?,
    val expiresAt: Instant,
)
