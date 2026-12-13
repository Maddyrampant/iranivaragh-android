package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.PublicShippingCampaign
import ir.iraniyaragh.core.model.PublicShippingCampaignRepository
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.MoneyDto
import java.time.Instant
import javax.inject.Inject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers

interface PublicCampaignApi {
    @GET("promotions/public")
    @Headers("Cache-Control: no-cache")
    suspend fun promotions(): Response<ApiEnvelope<PublicCampaignListDto>>
}

@Serializable data class PublicCampaignListDto(val items: List<PublicCampaignItemDto>)
@Serializable data class PublicCampaignItemDto(
    val kind: String,
    val scheduled: Boolean,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val scope: PublicCampaignScopeDto,
    val shippingNotice: PublicShippingNoticeDto? = null,
)
@Serializable data class PublicCampaignScopeDto(val all: Boolean, val exceptProductIds: List<String> = emptyList())
@Serializable data class PublicShippingNoticeDto(val cities: List<String>, val minimumOrder: MoneyDto)

class PublicShippingCampaignRepositoryImpl @Inject constructor(
    private val api: PublicCampaignApi,
    private val json: Json,
) : PublicShippingCampaignRepository {
    override suspend fun campaigns() = executeEnvelope(json, { api.promotions() }) { payload ->
        payload.items.mapNotNull(PublicCampaignItemDto::toPublicShippingOrNull)
    }
}

internal fun PublicCampaignItemDto.toPublicShippingOrNull(): PublicShippingCampaign? {
    if (kind != "FREE_SHIPPING" || scheduled || !scope.all || scope.exceptProductIds.isNotEmpty()) return null
    val notice = shippingNotice ?: return null
    val amount = notice.minimumOrder.toDomainOrNull()?.takeIf { it.amount.signum() > 0 } ?: return null
    if (notice.cities.size > 3 || notice.cities.any { it.isBlank() } ||
        notice.cities.distinct().size != notice.cities.size
    ) return null
    val starts = startsAt?.let { runCatching { Instant.parse(it) }.getOrNull() ?: return null }
    val ends = endsAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    if (starts != null && starts >= ends) return null
    return PublicShippingCampaign(notice.cities, amount, starts, ends)
}
