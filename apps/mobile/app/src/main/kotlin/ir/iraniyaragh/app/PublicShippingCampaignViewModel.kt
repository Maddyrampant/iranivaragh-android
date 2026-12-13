package ir.iraniyaragh.app

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppResult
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

@HiltViewModel
class PublicShippingCampaignViewModel @Inject constructor(
    repository: PublicShippingCampaignRepository,
) : ViewModel() {
    // One foreground request per minute for the app, never a request per card.
    // Replayed state clears as soon as the last foreground collector goes away.
    val state = flow<PublicShippingCampaign?> {
        while (coroutineContext.isActive) {
            emit(null)
            val promotions = (repository.campaigns() as? AppResult.Success)?.data.orEmpty()
            val refreshAt = SystemClock.elapsedRealtime() + CAMPAIGN_REFRESH_MS
            do {
                val now = Instant.now()
                val active = promotions.firstOrNull { it.isActiveAt(now) }
                emit(active)
                val untilRefresh = refreshAt - SystemClock.elapsedRealtime()
                if (untilRefresh <= 0L) break
                val untilExpiry = active?.let {
                    // Avoid overflow for unusually distant server dates.
                    if (it.endsAt >= now.plusMillis(untilRefresh)) untilRefresh
                    else (it.endsAt.toEpochMilli() - now.toEpochMilli()).coerceAtLeast(1L)
                } ?: untilRefresh
                delay(minOf(untilRefresh, untilExpiry))
            } while (coroutineContext.isActive)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), null)
}
