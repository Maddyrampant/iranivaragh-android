package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import java.time.Instant

data class PublicShippingCampaign(
    val cities: List<String>,
    val minimumOrder: Money,
    val startsAt: Instant?,
    val endsAt: Instant,
) {
    fun isActiveAt(time: Instant) = (startsAt == null || startsAt <= time) && endsAt > time
}

sealed interface ProductCampaignScope {
    fun contains(productId: String): Boolean

    data class AllExcept(val excluded: Set<String>) : ProductCampaignScope {
        override fun contains(productId: String) = productId !in excluded
    }

    data class Selected(val included: Set<String>) : ProductCampaignScope {
        override fun contains(productId: String) = productId in included
    }
}

data class PublicProductCampaign(
    val scope: ProductCampaignScope,
    val label: String,
    val scheduled: Boolean,
    val tiered: Boolean,
    val startsAt: Instant?,
    val endsAt: Instant?,
) {
    fun isVisibleAt(time: Instant) = (endsAt == null || endsAt > time) &&
        if (scheduled) startsAt != null && startsAt > time else startsAt == null || startsAt <= time
}

data class PublicStorefrontCampaigns(
    val shipping: List<PublicShippingCampaign> = emptyList(),
    val products: List<PublicProductCampaign> = emptyList(),
)

interface PublicShippingCampaignRepository {
    suspend fun campaigns(): AppResult<PublicStorefrontCampaigns>
}
