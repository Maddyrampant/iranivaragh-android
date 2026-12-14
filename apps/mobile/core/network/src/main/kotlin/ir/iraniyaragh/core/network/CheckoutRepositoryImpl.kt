package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CheckoutAddress
import ir.iraniyaragh.core.model.CheckoutOutcome
import ir.iraniyaragh.core.model.CheckoutPreview
import ir.iraniyaragh.core.model.CheckoutRepository
import ir.iraniyaragh.core.model.DeliveryGeography
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.CheckoutPreviewRequestDto
import ir.iraniyaragh.core.network.dto.CheckoutRequestDto
import kotlinx.serialization.json.Json
import javax.inject.Inject

class CheckoutRepositoryImpl @Inject constructor(
    private val api: CheckoutApi,
    private val json: Json,
    private val sessionManager: SessionManager,
    private val idempotency: IdempotencyRunner,
) : CheckoutRepository {
    override suspend fun destinations(): AppResult<DeliveryGeography> =
        executeEnvelope(json, { api.destinations() }) { it.toDomainOrNull() }

    override suspend fun preview(address: CheckoutAddress): AppResult<CheckoutPreview> {
        validateAddress(address)?.let { return AppResult.Failure(it) }
        return executeEnvelope(json, { api.preview(CheckoutPreviewRequestDto(address.toDto())) }) {
            it.toDomainOrNull()
        }
    }

    override suspend fun create(address: CheckoutAddress, shippingQuoteId: String): AppResult<CheckoutOutcome> {
        validateAddress(address)?.let { return AppResult.Failure(it) }
        if (shippingQuoteId.isBlank()) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "SHIPPING_QUOTE_REQUIRED"))
        }
        val identity = sessionManager.sessionState.value
            ?: return AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        val addressDto = address.toDto()
        val payload = json.encodeToString(
            PendingOperationPayload(
                address = addressDto,
                shippingQuoteId = shippingQuoteId,
            ),
        )
        val result = idempotency.run(
            kind = "CHECKOUT_CREATE",
            scope = "user:${identity.userId}",
            fingerprint = "$shippingQuoteId:${address.fingerprint()}",
            payload = payload,
        ) { key ->
            executeEnvelope(json, { api.create(key, CheckoutRequestDto(addressDto, shippingQuoteId)) }) {
                it.toDomainOrNull()
            }
        }
        return when (result) {
            is AppResult.Success -> AppResult.Success(CheckoutOutcome.Created(result.data))
            is AppResult.Failure -> when {
                result.error.isQuoteChanged() -> AppResult.Success(CheckoutOutcome.QuoteChanged(result.error))
                result.error.isStockConflict() -> AppResult.Success(CheckoutOutcome.StockConflict(result.error))
                else -> AppResult.Failure(result.error)
            }
        }
    }

    private fun validateAddress(address: CheckoutAddress): AppError? = when {
        address.provinceCode.isBlank() || address.provinceCode.length > 120 -> invalidAddress()
        address.city.isBlank() || address.city.length > 120 -> invalidAddress()
        address.address.isBlank() || address.address.length > 500 -> invalidAddress()
        address.postalCode.isBlank() || address.postalCode.length > 20 -> invalidAddress()
        address.recipient.isBlank() || address.recipient.length > 120 -> invalidAddress()
        address.mobile.isBlank() || address.mobile.length > 20 -> invalidAddress()
        else -> null
    }

    private fun invalidAddress() = AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST", message = "Address is incomplete")

    private fun CheckoutAddress.fingerprint(): String = listOf(
        provinceCode,
        city,
        address,
        postalCode,
        recipient,
        mobile,
    ).let { legacy ->
        val selected = destination
        if (selected == null) legacy else legacy + listOf(selected.version.toString(), selected.provinceId, selected.cityId)
    }.joinToString("|")
}
