package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.ProductCampaignScope
import ir.iraniyaragh.core.model.PublicProductCampaign
import ir.iraniyaragh.core.model.PublicStorefrontCampaigns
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
    val name: String? = null,
    val badgeText: String? = null,
)
@Serializable data class PublicCampaignScopeDto(
    val all: Boolean,
    val exceptProductIds: List<String>? = null,
    val productIds: List<String>? = null,
)
@Serializable data class PublicShippingNoticeDto(val cities: List<String>, val minimumOrder: MoneyDto)

class PublicShippingCampaignRepositoryImpl @Inject constructor(
    private val api: PublicCampaignApi,
    private val json: Json,
) : PublicShippingCampaignRepository {
    override suspend fun campaigns() = executeEnvelope(json, { api.promotions() }) { payload ->
        PublicStorefrontCampaigns(
            shipping = payload.items.mapNotNull(PublicCampaignItemDto::toPublicShippingOrNull),
            products = payload.items.mapNotNull(PublicCampaignItemDto::toPublicProductOrNull),
        )
    }
}

internal fun PublicCampaignItemDto.toPublicShippingOrNull(): PublicShippingCampaign? {
    if (kind != "FREE_SHIPPING" || scheduled || !scope.all || scope.exceptProductIds != emptyList<String>() || scope.productIds != null) return null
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

private val productPromotionKinds = setOf("PERCENTAGE", "FIXED_CART", "FIXED_ITEM", "TIERED_UNIT_PRICE", "FIXED_BUNDLE_PRICE")

internal fun PublicCampaignItemDto.toPublicProductOrNull(): PublicProductCampaign? {
    if (kind !in productPromotionKinds || shippingNotice != null) return null
    val productScope = if (scope.all) {
        if (scope.productIds != null) return null
        ProductCampaignScope.AllExcept(scope.exceptProductIds?.validIds() ?: return null)
    } else {
        if (scope.exceptProductIds != null) return null
        ProductCampaignScope.Selected(scope.productIds?.validIds()?.takeIf { it.isNotEmpty() } ?: return null)
    }
    val rawLabel = (badgeText ?: name)?.trim()?.takeIf { it.isNotEmpty() && it.none(Char::isISOControl) } ?: return null
    val start = startsAt?.let { runCatching { Instant.parse(it) }.getOrNull() ?: return null }
    val end = endsAt?.let { runCatching { Instant.parse(it) }.getOrNull() ?: return null }
    if ((scheduled && start == null) || (start != null && end != null && start >= end)) return null
    return PublicProductCampaign(productScope, rawLabel, scheduled, kind == "TIERED_UNIT_PRICE", start, end)
}

private fun List<String>.validIds(): Set<String>? =
    takeIf { entries -> entries.none { it.isBlank() || it.length > 191 } }?.toSet()
