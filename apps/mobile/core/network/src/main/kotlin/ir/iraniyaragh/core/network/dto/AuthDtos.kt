package ir.iraniyaragh.core.network.dto

import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.OtpCode
import ir.iraniyaragh.core.model.RefreshToken
import kotlinx.serialization.Serializable

@Serializable
data class OtpRequestDto(
    val mobile: String,
    val client: String,
    val instanceId: InstanceId,
)

@Serializable
data class OtpVerifyRequestDto(
    val challengeId: String,
    val code: OtpCode,
    val deviceName: String? = null,
    val client: String,
    val instanceId: InstanceId,
)

@Serializable
data class NativeCredentialsDto(
    val refreshToken: RefreshToken,
    val instanceId: InstanceId,
)

@Serializable
data class OtpChallengeDataDto(
    val challengeId: String,
    val expiresInSeconds: Int,
    val resendAfterSeconds: Int,
    val deliveryStatus: String? = null,
)

@Serializable
data class PrincipalDto(
    val userId: String,
    val sessionId: String,
    val authenticationLevel: String,
    val permissions: List<String> = emptyList(),
    val authenticatedAt: String,
    val accessExpiresAt: String,
)

@Serializable
data class NativeSessionDataDto(
    val accessToken: AccessToken,
    val tokenType: String,
    val expiresInSeconds: Int,
    val refreshToken: RefreshToken,
    val refreshExpiresAt: String,
    val principal: PrincipalDto,
)

@Serializable
data class MeDataDto(val principal: PrincipalDto)

@Serializable
data class SessionDto(
    val sessionId: String,
    val current: Boolean,
    val deviceName: String? = null,
    val authenticationLevel: String,
    val createdAt: String,
    val lastUsedAt: String? = null,
    val expiresAt: String,
)

@Serializable
data class SessionsDataDto(val sessions: List<SessionDto>)

@Serializable
data object EmptyDataDto

@Serializable
data class CustomerAddressDto(
    val id: String,
    val label: String,
    val receiverName: String,
    val mobile: String,
    val provinceCode: String,
    val city: String,
    val addressLine: String,
    val postalCode: String? = null,
    val isDefault: Boolean,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class CustomerAccountDto(
    val id: String,
    val mobile: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val version: Int,
    val addresses: List<CustomerAddressDto> = emptyList(),
)

@Serializable
data class CustomerAccountDataDto(val account: CustomerAccountDto)

@Serializable
data class CustomerUpdateRequestDto(
    val expectedVersion: Int,
    val firstName: String? = null,
    val lastName: String? = null,
)

@Serializable
data class AddressInputDto(
    val label: String,
    val receiverName: String,
    val mobile: String,
    val provinceCode: String,
    val city: String,
    val addressLine: String,
    val postalCode: String? = null,
    val isDefault: Boolean = false,
)

@Serializable
data class CustomerAddressesRequestDto(
    val expectedVersion: Int,
    val addresses: List<AddressInputDto>,
)

@Serializable
data class WishlistItemDto(val id: String, val slug: String)

@Serializable
data class WishlistDataDto(val items: List<WishlistItemDto>)

@Serializable
data class WishlistSetRequestDto(val slug: String, val enabled: Boolean)

@Serializable
data class WishlistMergeRequestDto(val slugs: List<String>)
