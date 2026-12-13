package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.PublicCommerceEstimateRepository
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.PublicLineEstimate
import ir.iraniyaragh.core.model.PublicPricePoint
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.MoneyDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST
import javax.inject.Inject

interface PublicCommerceEstimateApi {
    @POST("commerce/estimate")
    @Headers("Cache-Control: no-store")
    suspend fun estimate(@Body input: PublicEstimateInputDto): Response<ApiEnvelope<PublicEstimateDataDto>>
}

@Serializable data class PublicEstimateLineInputDto(val variantId: String, val quantity: Int)
@Serializable data class PublicEstimateBasketDto(val lines: List<PublicEstimateLineInputDto>)
@Serializable data class PublicEstimateDestinationDto(val version: Int, val provinceId: String, val cityId: String)
@Serializable data class PublicEstimateInputDto(
    val basket: PublicEstimateBasketDto,
    val destination: PublicEstimateDestinationDto? = null,
)
@Serializable data class PublicEstimateDataDto(val lines: List<EstimateLineDto>, val shipping: EstimateShippingDto? = null)
@Serializable data class EstimateShippingDto(
    val state: String,
    val methodTitle: String? = null,
    val remainingAmount: MoneyDto? = null,
    val remainingQuantity: Int? = null,
    val progress: Int? = null,
)
@Serializable data class EstimateLineDto(
    val variantId: String,
    val quantity: Int,
    val current: EstimatePointDto?,
    val tiers: List<EstimatePointDto>,
)
@Serializable data class EstimatePointDto(
    val quantity: Int,
    val lineTotal: MoneyDto,
    val unitPrice: MoneyDto?,
    val tierSaving: MoneyDto,
    val trade: Boolean,
)

class PublicCommerceEstimateRepositoryImpl @Inject constructor(
    private val api: PublicCommerceEstimateApi,
    private val json: Json,
) : PublicCommerceEstimateRepository {
    override suspend fun estimateShipping(
        lines: List<PublicEstimateRequest>,
        destination: DeliveryDestination?,
    ): AppResult<BasketShippingEstimate> {
        val body = basketEstimateInputOrNull(lines, destination)
            ?: return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        return executeEnvelope(json, { api.estimate(body) }) { it.toBasketShippingOrNull(lines, destination) }
    }

    override suspend fun estimate(request: PublicEstimateRequest): AppResult<PublicLineEstimate> {
        if (request.variantId.isBlank() || request.quantity !in 1..999999) {
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        }
        val body = PublicEstimateInputDto(PublicEstimateBasketDto(
            listOf(PublicEstimateLineInputDto(request.variantId, request.quantity)),
        ))
        return executeEnvelope(json, { api.estimate(body) }) { it.toDomainOrNull(request) }
    }
}

internal fun PublicEstimateDataDto.toDomainOrNull(request: PublicEstimateRequest): PublicLineEstimate? {
    val line = lines.singleOrNull() ?: return null
    if (line.variantId != request.variantId || line.quantity != request.quantity) return null
    if (line.current != null && line.current.quantity != request.quantity) return null
    val current = line.current?.let { it.toDomainOrNull() ?: return null }
    val tiers = line.tiers.map { it.toDomainOrNull() ?: return null }.sortedBy { it.quantity }
    if (tiers.map { it.quantity }.distinct().size != tiers.size) return null
    return PublicLineEstimate(request, current, tiers, shipping?.state == "CHOOSE_DESTINATION")
}

private fun EstimatePointDto.toDomainOrNull(): PublicPricePoint? {
    if (quantity !in 1..999999 || trade) return null
    val total = lineTotal.toDomainOrNull() ?: return null
    val unit = unitPrice?.let { it.toDomainOrNull() ?: return null }
    val saving = tierSaving.toDomainOrNull() ?: return null
    return PublicPricePoint(quantity, total, unit, saving)
}

private val estimateVariantId = Regex("[A-Za-z0-9_-]{1,191}")
private val estimateDestinationId = Regex("[A-Za-z0-9_-]{1,40}")

internal fun basketEstimateInputOrNull(
    lines: List<PublicEstimateRequest>,
    destination: DeliveryDestination?,
): PublicEstimateInputDto? {
    if (lines.size !in 1..100 || lines.map { it.variantId }.distinct().size != lines.size ||
        lines.any { !estimateVariantId.matches(it.variantId) || it.quantity !in 1..999999 }
    ) return null
    if (destination != null && (destination.version < 1 || !estimateDestinationId.matches(destination.provinceId) ||
            !estimateDestinationId.matches(destination.cityId))
    ) return null
    return PublicEstimateInputDto(
        basket = PublicEstimateBasketDto(lines.map { PublicEstimateLineInputDto(it.variantId, it.quantity) }),
        destination = destination?.let { PublicEstimateDestinationDto(it.version, it.provinceId, it.cityId) },
    )
}

internal fun PublicEstimateDataDto.toBasketShippingOrNull(
    requested: List<PublicEstimateRequest>,
    destination: DeliveryDestination?,
): BasketShippingEstimate? {
    if (lines.size != requested.size ||
        lines.map { PublicEstimateRequest(it.variantId, it.quantity) }.toSet() != requested.toSet()
    ) return null
    val quote = shipping ?: return BasketShippingEstimate.NotOffered
    return when (quote.state) {
        "UNAVAILABLE" -> if (destination != null) BasketShippingEstimate.NotOffered else null
        "CHOOSE_DESTINATION" -> if (destination == null) BasketShippingEstimate.ChooseDestination else null
        "FREE", "PROGRESS" -> {
            if (destination == null) return null
            val method = quote.methodTitle?.trim()?.takeIf(String::isNotEmpty) ?: return null
            if (quote.state == "FREE") return BasketShippingEstimate.Free(method)
            val amount = quote.remainingAmount?.toDomainOrNull() ?: return null
            val quantity = quote.remainingQuantity?.takeIf { it >= 0 } ?: return null
            val progress = quote.progress?.takeIf { it in 0..99 } ?: return null
            if (amount.amount.signum() < 0 || (amount.amount.signum() == 0 && quantity == 0)) return null
            BasketShippingEstimate.Progress(method, amount, quantity, progress)
        }
        else -> null
    }
}
