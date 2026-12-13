package ir.iraniyaragh.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.designsystem.InStockColor
import ir.iraniyaragh.core.designsystem.LowStockColor
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.Banner
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.StockStatus

@Composable
fun ProductCard(
    product: ProductSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickCart: (() -> Unit)? = null,
    quickCartBusy: Boolean = false,
    quickCartEnabled: Boolean = true,
) {
    val scale = designScale()
    val start = product.startingPrice?.amount
    val validPreviousPrice = product.previousPrice?.amount?.takeIf { start != null && it > start }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = scale.elevation),
        shape = RoundedCornerShape(scale.radiusMd),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(scale.cardImageHeight)) {
                RemoteImage(
                    url = ImageUrls.preferred(product.image?.sources),
                    contentDescription = product.image?.alt?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.product_image_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                CompareAction(product, Modifier.align(Alignment.TopEnd))
                if (validPreviousPrice != null) {
                    Box(
                        modifier = Modifier
                            .padding(scale.spaceXs)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(scale.radiusSm))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = scale.spaceSm, vertical = scale.spaceXxs),
                    ) {
                        Text(
                            text = stringResource(ir.iraniyaragh.core.designsystem.R.string.special_offer),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            Column(Modifier.padding(scale.spaceSm)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                product.startingPrice?.amount?.let {
                    Text(stringResource(R.string.product_card_starting_price), style = MaterialTheme.typography.labelSmall)
                    PriceText(
                        amount = it,
                        modifier = Modifier.padding(top = scale.spaceXs),
                        emphasized = true,
                    )
                }
                validPreviousPrice?.let { previous ->
                    Text(
                        text = MoneyFormatter.toman(
                            previous,
                            stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.padding(top = scale.spaceXxs),
                    )
                }
                StockBadge(
                    status = product.stockStatus,
                    modifier = Modifier.padding(top = scale.spaceXs),
                )
                val badge = productCampaignBadge(product.id, LocalProductCampaigns.current)
                if (badge != null) {
                    ProductCampaignBadge(badge, Modifier.padding(top = scale.spaceXs))
                }
                if (product.stockStatus == StockStatus.IN_STOCK || product.stockStatus == StockStatus.LOW_STOCK) {
                    LocalPublicShippingCampaign.current?.let { campaign ->
                        ShippingCampaignNotice(campaign, Modifier.padding(top = scale.spaceXs))
                    }
                }
                if (onQuickCart != null) {
                    val fontScale = LocalDensity.current.fontScale
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = scale.spaceXs)) {
                        val canAdd = quickCartEnabled && product.stockStatus != StockStatus.OUT_OF_STOCK
                        val addLabel = stringResource(if (quickCartBusy) R.string.product_card_adding else R.string.product_card_add)
                        val viewLabel = stringResource(R.string.product_card_view)
                        if (maxWidth >= 280.dp && fontScale <= 1.3f) {
                            Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
                                TextButton(onClick = onClick, modifier = Modifier.weight(1f)) { Text(viewLabel) }
                                Button(onClick = onQuickCart, enabled = canAdd, modifier = Modifier.weight(1f)) { Text(addLabel) }
                            }
                        } else {
                            Column {
                                TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(viewLabel) }
                                Button(onClick = onQuickCart, enabled = canAdd, modifier = Modifier.fillMaxWidth()) { Text(addLabel) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StockBadge(status: StockStatus, modifier: Modifier = Modifier) {
    val scale = designScale()
    val label = when (status) {
        StockStatus.IN_STOCK -> R.string.stock_in_stock
        StockStatus.LOW_STOCK -> R.string.stock_low
        StockStatus.OUT_OF_STOCK -> R.string.stock_out
        StockStatus.UNKNOWN -> R.string.stock_unknown
    }
    val container = when (status) {
        StockStatus.IN_STOCK -> InStockColor
        StockStatus.LOW_STOCK -> LowStockColor
        StockStatus.OUT_OF_STOCK -> MaterialTheme.colorScheme.error
        StockStatus.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (status) {
        StockStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
        StockStatus.OUT_OF_STOCK -> MaterialTheme.colorScheme.onError
        else -> if (container.luminance() > .40f) MaterialTheme.colorScheme.background else Color.White
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(scale.radiusSm))
            .background(container)
            .padding(horizontal = scale.spaceSm, vertical = scale.spaceXxs),
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelSmall,
            color = content,
        )
    }
}

@Composable
fun ProductCardSkeleton(modifier: Modifier = Modifier) {
    val scale = designScale()
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = scale.elevation),
        shape = RoundedCornerShape(scale.radiusMd),
    ) {
        Column {
            SkeletonBox(Modifier.fillMaxWidth().height(scale.cardImageHeight))
            Column(Modifier.padding(scale.spaceSm)) {
                SkeletonBox(Modifier.fillMaxWidth().height(scale.spaceMd))
                SkeletonBox(
                    Modifier
                        .padding(top = scale.spaceXs)
                        .fillMaxWidth(0.62f)
                        .height(scale.spaceLg),
                )
            }
        }
    }
}

@Composable
fun BannerCard(banner: Banner, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scale = designScale()
    val clickLabel = banner.ctaLabel.ifBlank { stringResource(ir.iraniyaragh.core.designsystem.R.string.action_open) }
    Card(
        modifier = modifier.clickable(onClickLabel = clickLabel, onClick = onClick),
        shape = RoundedCornerShape(scale.radiusLg),
        elevation = CardDefaults.cardElevation(defaultElevation = scale.elevation),
    ) {
        Box(Modifier.fillMaxSize()) {
            RemoteImage(
                url = ImageUrls.forDisplay(banner.imageUrl),
                contentDescription = banner.imageAlt.takeIf { it.isNotBlank() } ?: banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                            startY = 0f,
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(scale.spaceMd),
            ) {
                if (banner.title.isNotBlank()) {
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val subtitle = banner.subtitle
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (banner.ctaLabel.isNotBlank()) {
                    Text(
                        text = banner.ctaLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier
                            .padding(top = scale.spaceXs)
                            .clip(RoundedCornerShape(scale.radiusSm))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = scale.spaceSm, vertical = scale.spaceXxs),
                    )
                }
            }
        }
    }
}

@Composable
fun SelectablePill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scale = designScale()
    SuggestionChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        modifier = modifier.height(scale.touchTarget),
    )
}

@Composable
fun SkeletonBox(modifier: Modifier = Modifier) {
    val scale = designScale()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(scale.radiusSm))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Preview(showBackground = true)
@Composable
private fun ProductCardPreview() {
    IraniyaraghTheme {
        SkeletonBox(Modifier.fillMaxWidth().height(80.dp))
    }
}
