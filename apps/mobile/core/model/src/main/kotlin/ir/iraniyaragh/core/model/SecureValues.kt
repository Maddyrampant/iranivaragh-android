package ir.iraniyaragh.core.model

import java.time.Instant
import java.util.Base64
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = AccessTokenSerializer::class)
@JvmInline
value class AccessToken(val value: String) {
    override fun toString(): String = "AccessToken(REDACTED)"
}

object AccessTokenSerializer : KSerializer<AccessToken> {
    override val descriptor = PrimitiveSerialDescriptor("AccessToken", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: AccessToken) = encoder.encodeString(value.value)
    override fun deserialize(decoder: Decoder): AccessToken = AccessToken(decoder.decodeString())
}

@Serializable(with = RefreshTokenSerializer::class)
@JvmInline
value class RefreshToken(val value: String) {
    override fun toString(): String = "RefreshToken(REDACTED)"

    companion object {
        private const val BYTES = 32
        private const val LENGTH = 43
        private val pattern = Regex("[A-Za-z0-9_-]{$LENGTH}")

        fun generate(): RefreshToken {
            val bytes = ByteArray(BYTES)
            java.security.SecureRandom().nextBytes(bytes)
            return RefreshToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
        }

        fun isCanonical(value: String): Boolean {
            if (!pattern.matches(value)) return false
            val bytes = runCatching { Base64.getUrlDecoder().decode(value) }.getOrNull() ?: return false
            return bytes.size == BYTES && Base64.getUrlEncoder().withoutPadding().encodeToString(bytes) == value
        }
    }
}

object RefreshTokenSerializer : KSerializer<RefreshToken> {
    override val descriptor = PrimitiveSerialDescriptor("RefreshToken", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: RefreshToken) = encoder.encodeString(value.value)
    override fun deserialize(decoder: Decoder): RefreshToken = RefreshToken(decoder.decodeString())
}

@Serializable(with = InstanceIdSerializer::class)
@JvmInline
value class InstanceId(val value: String) {
    override fun toString(): String = "InstanceId(REDACTED)"

    companion object {
        private const val BYTES = 32
        private const val LENGTH = 43
        private val pattern = Regex("[A-Za-z0-9_-]{$LENGTH}")

        fun generate(): InstanceId {
            val bytes = ByteArray(BYTES)
            java.security.SecureRandom().nextBytes(bytes)
            return InstanceId(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
        }

        fun isCanonical(value: String): Boolean {
            if (!pattern.matches(value)) return false
            val bytes = runCatching { Base64.getUrlDecoder().decode(value) }.getOrNull() ?: return false
            return bytes.size == BYTES && Base64.getUrlEncoder().withoutPadding().encodeToString(bytes) == value
        }
    }
}

object InstanceIdSerializer : KSerializer<InstanceId> {
    override val descriptor = PrimitiveSerialDescriptor("InstanceId", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: InstanceId) = encoder.encodeString(value.value)
    override fun deserialize(decoder: Decoder): InstanceId = InstanceId(decoder.decodeString())
}

@Serializable(with = OtpCodeSerializer::class)
@JvmInline
value class OtpCode(val value: String) {
    override fun toString(): String = "OtpCode(REDACTED)"

    companion object {
        fun isValid(value: String): Boolean = value.length == 6 && value.all { it in '0'..'9' }
    }
}

object OtpCodeSerializer : KSerializer<OtpCode> {
    override val descriptor = PrimitiveSerialDescriptor("OtpCode", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: OtpCode) = encoder.encodeString(value.value)
    override fun deserialize(decoder: Decoder): OtpCode = OtpCode(decoder.decodeString())
}

data class StoredSession(
    val refreshToken: RefreshToken,
    val instanceId: InstanceId,
    val refreshExpiresAt: Instant,
    val generation: String,
    val userId: String,
)

data class SessionIdentity(val userId: String, val generation: String)

enum class SessionEventReason { INVALIDATED, REPLAY_DETECTED, SIGNED_OUT }

data class SessionEvent(val reason: SessionEventReason, val generation: String)

interface SessionStateProvider {
    val sessionState: kotlinx.coroutines.flow.StateFlow<SessionIdentity?>
}

interface SessionEventBus {
    val events: kotlinx.coroutines.flow.SharedFlow<SessionEvent>
    fun publish(event: SessionEvent)
}
