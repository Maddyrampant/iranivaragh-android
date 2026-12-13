package ir.iraniyaragh.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.PublicShippingCampaign
import java.math.BigInteger

val LocalPublicShippingCampaign = staticCompositionLocalOf<PublicShippingCampaign?> { null }

internal data class ShippingThreshold(val strict: Boolean, val displayRials: BigInteger)

internal fun shippingThreshold(amount: BigInteger): ShippingThreshold {
    val rialsInToman = MoneyFormatter.RIALS_PER_TOMAN.toBigInteger()
    // Parity with the site's +1-rial representation of an order strictly over a whole toman.
    val strict = amount > BigInteger.ONE && amount.mod(rialsInToman) == BigInteger.ONE
    return ShippingThreshold(strict, if (strict) amount - BigInteger.ONE else amount)
}

@Composable
internal fun ShippingCampaignNotice(campaign: PublicShippingCampaign, modifier: Modifier = Modifier) {
    val scale = designScale()
    val threshold = shippingThreshold(campaign.minimumOrder.amount)
    val millionToman = 10_000_000.toBigInteger()
    val amount = if (threshold.displayRials.mod(millionToman) == BigInteger.ZERO) {
        stringResource(R.string.shipping_campaign_millions, Persian.formatNumber(threshold.displayRials / millionToman))
    } else {
        MoneyFormatter.toman(
            threshold.displayRials,
            stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman),
        )
    }
    val title = if (campaign.cities.isEmpty()) {
        stringResource(R.string.shipping_campaign_nationwide)
    } else {
        stringResource(R.string.shipping_campaign_cities, campaign.cities.joinToString(stringResource(R.string.shipping_campaign_city_join)))
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(Modifier.padding(scale.spaceXs)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(
                stringResource(if (threshold.strict) R.string.shipping_campaign_over else R.string.shipping_campaign_at_least, amount),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
