package ir.iraniyaragh.core.model

import java.time.Instant

data class CustomerAddress(
    val id: String,
    val label: String,
    val receiverName: String,
    val mobile: String,
    val provinceCode: String,
    val city: String,
    val addressLine: String,
    val postalCode: String?,
    val isDefault: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class CustomerAccount(
    val id: String,
    val mobile: String,
    val firstName: String?,
    val lastName: String?,
    val version: Int,
    val addresses: List<CustomerAddress>,
)

data class AddressDraft(
    val label: String,
    val receiverName: String,
    val mobile: String,
    val provinceCode: String,
    val city: String,
    val addressLine: String,
    val postalCode: String? = null,
    val isDefault: Boolean = false,
)
