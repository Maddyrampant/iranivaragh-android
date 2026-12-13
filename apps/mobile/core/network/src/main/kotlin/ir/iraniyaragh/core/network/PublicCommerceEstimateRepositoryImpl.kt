package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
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
@Serializable data class PublicEstimateInputDto(val basket: PublicEstimateBasketDto)
@Serializable data class PublicEstimateDataDto(val lines: List<EstimateLineDto>, val shipping: EstimateShippingDto? = null)
@Serializable data class EstimateShippingDto(val state: String)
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
