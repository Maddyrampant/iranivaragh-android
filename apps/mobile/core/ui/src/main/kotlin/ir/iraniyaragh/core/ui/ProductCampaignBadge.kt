package ir.iraniyaragh.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.PublicProductCampaign

val LocalProductCampaigns = staticCompositionLocalOf<List<PublicProductCampaign>> { emptyList() }

internal fun productCampaignBadge(productId: String, campaigns: List<PublicProductCampaign>): PublicProductCampaign? {
    if (productId.isBlank()) return null
    val matches = campaigns.filter { it.scope.contains(productId) }
    return matches.firstOrNull { !it.scheduled && !it.tiered }
        ?: matches.firstOrNull { !it.scheduled && it.tiered }
        ?: matches.firstOrNull { it.scheduled }
}

@Composable
internal fun ProductCampaignBadge(badge: PublicProductCampaign, modifier: Modifier = Modifier) {
    val scale = designScale()
    val title = when {
        badge.scheduled -> stringResource(R.string.product_campaign_scheduled, badge.label)
        badge.tiered -> stringResource(R.string.product_campaign_tiered)
        else -> badge.label
    }
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = if (badge.scheduled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (badge.scheduled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(title, modifier = Modifier.padding(horizontal = scale.spaceSm, vertical = scale.spaceXs),
            style = MaterialTheme.typography.labelSmall)
    }
}
