package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.AddressDraft
import ir.iraniyaragh.core.model.CustomerAccount
import ir.iraniyaragh.core.model.CustomerAddress
import ir.iraniyaragh.core.model.CustomerPrincipal
import ir.iraniyaragh.core.model.CustomerSession
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.OtpChallenge
import ir.iraniyaragh.core.model.OtpDeliveryStatus
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.network.dto.AddressInputDto
import ir.iraniyaragh.core.network.dto.CustomerAccountDto
import ir.iraniyaragh.core.network.dto.CustomerAddressDto
import ir.iraniyaragh.core.network.dto.MeDataDto
import ir.iraniyaragh.core.network.dto.NativeSessionDataDto
import ir.iraniyaragh.core.network.dto.OtpChallengeDataDto
import ir.iraniyaragh.core.network.dto.PrincipalDto
import ir.iraniyaragh.core.network.dto.SessionDto
import ir.iraniyaragh.core.network.dto.SessionsDataDto
import ir.iraniyaragh.core.network.dto.WishlistDataDto
import ir.iraniyaragh.core.network.dto.WishlistItemDto
import java.time.Instant

internal fun OtpChallengeDataDto.toDomain(): OtpChallenge? {
    val deliveryStatus = when (deliveryStatus) {
        null -> OtpDeliveryStatus.UNKNOWN_RESULT
        "accepted" -> OtpDeliveryStatus.ACCEPTED
        "unknown_result" -> OtpDeliveryStatus.UNKNOWN_RESULT
        else -> return null
    }
    return OtpChallenge(
        challengeId = challengeId,
        expiresInSeconds = expiresInSeconds,
        resendAfterSeconds = resendAfterSeconds,
        deliveryStatus = deliveryStatus,
    )
}

internal fun PrincipalDto.toDomain(): CustomerPrincipal? {
    if (authenticationLevel != "CUSTOMER_OTP" || permissions.isNotEmpty()) return null
    return runCatching {
        CustomerPrincipal(
            userId = userId,
            sessionId = sessionId,
            authenticatedAt = Instant.parse(authenticatedAt),
            accessExpiresAt = Instant.parse(accessExpiresAt),
        )
    }.getOrNull()
}

internal fun NativeSessionDataDto.toDomain(): NativeSession? {
    if (tokenType != "Bearer" || expiresInSeconds != 600) return null
    if (!RefreshToken.isCanonical(refreshToken.value) || accessToken.value.isBlank()) return null
    val principal = principal.toDomain() ?: return null
    return runCatching {
        NativeSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            refreshExpiresAt = Instant.parse(refreshExpiresAt),
            principal = principal,
        )
    }.getOrNull()
}

internal fun MeDataDto.toDomain(): CustomerPrincipal? = principal.toDomain()

internal fun SessionDto.toDomain(): CustomerSession? {
    if (authenticationLevel != "CUSTOMER_OTP") return null
    return runCatching {
        CustomerSession(
            sessionId = sessionId,
            current = current,
            deviceName = deviceName,
            createdAt = Instant.parse(createdAt),
            lastUsedAt = lastUsedAt?.let(Instant::parse),
            expiresAt = Instant.parse(expiresAt),
        )
    }.getOrNull()
}

internal fun SessionsDataDto.toDomain(): List<CustomerSession>? {
    val mapped = sessions.map(SessionDto::toDomain)
    return if (mapped.any { it == null }) null else mapped.filterNotNull()
}

internal fun CustomerAddressDto.toDomain(): CustomerAddress? = runCatching {
    CustomerAddress(
        id = id,
        label = label,
        receiverName = receiverName,
        mobile = mobile,
        provinceCode = provinceCode,
        city = city,
        addressLine = addressLine,
        postalCode = postalCode,
        isDefault = isDefault,
        createdAt = Instant.parse(createdAt),
        updatedAt = Instant.parse(updatedAt),
    )
}.getOrNull()

internal fun CustomerAccountDto.toDomain(): CustomerAccount? {
    val mapped = addresses.map(CustomerAddressDto::toDomain)
    if (mapped.any { it == null }) return null
    return CustomerAccount(
        id = id,
        mobile = mobile,
        firstName = firstName,
        lastName = lastName,
        version = version,
        addresses = mapped.filterNotNull(),
    )
}

internal fun AddressDraft.toDto(): AddressInputDto = AddressInputDto(
    label = label,
    receiverName = receiverName,
    mobile = mobile,
    provinceCode = provinceCode,
    city = city,
    addressLine = addressLine,
    postalCode = postalCode,
    isDefault = isDefault,
)

internal fun WishlistItemDto.toDomain(): WishlistItem? = takeIf { id.isNotBlank() && slug.isNotBlank() }
    ?.let { WishlistItem(id = id, slug = slug) }

internal fun WishlistDataDto.toDomain(): List<WishlistItem>? {
    val mapped = items.map(WishlistItemDto::toDomain)
    return if (mapped.any { it == null }) null else mapped.filterNotNull()
}
