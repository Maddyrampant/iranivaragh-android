package ir.iraniyaragh.app

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.PublicProductCampaign
import ir.iraniyaragh.core.model.PublicStorefrontCampaigns
import ir.iraniyaragh.core.model.PublicShippingCampaign
import ir.iraniyaragh.core.model.PublicShippingCampaignRepository
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

private const val CAMPAIGN_REFRESH_MS = 60_000L

data class StorefrontCampaignSnapshot(
    val shipping: PublicShippingCampaign? = null,
    val products: List<PublicProductCampaign> = emptyList(),
)

@HiltViewModel
class PublicShippingCampaignViewModel @Inject constructor(
    repository: PublicShippingCampaignRepository,
) : ViewModel() {
    // One foreground request per minute for the app, never a request per card.
    // Replayed state clears as soon as the last foreground collector goes away.
    val state = flow {
        while (coroutineContext.isActive) {
            emit(StorefrontCampaignSnapshot())
            val feed = (repository.campaigns() as? AppResult.Success)?.data ?: PublicStorefrontCampaigns()
            val refreshAt = SystemClock.elapsedRealtime() + CAMPAIGN_REFRESH_MS
            do {
                val time = Instant.now()
                val visibleProducts = feed.products.filter { it.isVisibleAt(time) }
                val activeShipping = feed.shipping.firstOrNull { it.isActiveAt(time) }
                emit(StorefrontCampaignSnapshot(activeShipping, visibleProducts))
                val untilRefresh = refreshAt - SystemClock.elapsedRealtime()
                if (untilRefresh <= 0L) break
                val nextStart = visibleProducts.filter { it.scheduled }.mapNotNull { it.startsAt }.minOrNull()
                val nextEnd = (visibleProducts.mapNotNull { it.endsAt } + listOfNotNull(activeShipping?.endsAt)).minOrNull()
                val bound = time.plusMillis(untilRefresh)
                val boundary = listOfNotNull(nextStart, nextEnd).minOrNull()?.takeIf { it < bound }
                delay(boundary?.let { (it.toEpochMilli() - time.toEpochMilli()).coerceAtLeast(1L) } ?: untilRefresh)
                // Never promote an upcoming rule to active using a local guess: recheck the public feed.
                if (nextStart != null && nextStart == boundary && !Instant.now().isBefore(nextStart)) break
            } while (coroutineContext.isActive)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), StorefrontCampaignSnapshot())
}
