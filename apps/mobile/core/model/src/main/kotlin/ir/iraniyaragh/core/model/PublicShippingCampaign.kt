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

interface PublicShippingCampaignRepository {
    suspend fun campaigns(): AppResult<List<PublicShippingCampaign>>
}
