package ir.iraniyaragh.feature.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.NoticeCard
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.model.ShopContent
import ir.iraniyaragh.core.model.ShopSectionContent
import ir.iraniyaragh.core.ui.BannerCard
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.ProductCard
import ir.iraniyaragh.core.ui.SelectablePill

@Composable
fun ShopRoute(
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ShopViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShopScreen(
        state = state,
        onRetry = viewModel::load,
        onProductClick = onProductClick,
        onCategoryClick = onCategoryClick,
        onBrandClick = onBrandClick,
        onSearchClick = onSearchClick,
        modifier = modifier,
    )
}

@Composable
fun ShopScreen(
    state: ShopUiState,
    onRetry: () -> Unit,
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val content = state.content
        when {
            content != null -> ShopContentList(
                content = content,
                state = state,
                onRetry = onRetry,
                onProductClick = onProductClick,
                onCategoryClick = onCategoryClick,
                onBrandClick = onBrandClick,
                onSearchClick = onSearchClick,
            )
            state.error != null -> ErrorRow(message = errorLabel(state.error), onRetry = onRetry)
            state.isLoading -> LoadingRow()
            else -> EmptyState(
                title = stringResource(R.string.shop_empty_section),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onRetry,
            )
        }
    }
}

@Composable
private fun ShopContentList(
    content: ShopContent,
    state: ShopUiState,
    onRetry: () -> Unit,
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onSearchClick: () -> Unit,
) {
    val scale = designScale()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = scale.gridMinWidth),
        contentPadding = PaddingValues(
            horizontal = scale.contentPadding,
            vertical = scale.spaceSm,
        ),
        horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                if (state.isLoading) LoadingRow(compact = true)
                if (state.showingCachedContent) NoticeCard(stringResource(R.string.shop_cached_notice))
                state.error?.let {
                    ErrorRow(
                        message = errorLabel(it, stringResource(ir.iraniyaragh.core.designsystem.R.string.error_partial)),
                        onRetry = onRetry,
                    )
                }
            }
        }
        if (content.config.hero.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CarouselRow(
                    items = content.config.hero,
                    showIndicators = true,
                    key = { it.id },
                ) { banner ->
                    BannerCard(
                        banner = banner,
                        onClick = onSearchClick,
                        modifier = Modifier.width(scale.bannerWidth).height(scale.bannerHeight),
                    )
                }
            }
        }
        if (content.categories.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(title = stringResource(R.string.shop_section_categories))
                    val categories = content.categories.flatMap(::flatten)
                    CarouselRow(items = categories, key = { it.id }) { category ->
                        SelectablePill(label = category.name, onClick = { onCategoryClick(category.id) })
                    }
                }
            }
        }
        if (content.brands.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(title = stringResource(R.string.shop_section_brands))
                    CarouselRow(items = content.brands, key = { it.id }) { brand ->
                        SelectablePill(label = brand.name, onClick = { onBrandClick(brand.id) })
                    }
                }
            }
        }
        content.sections.forEach { section ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(title = sectionTitle(section), subtitle = section.section.description.ifBlank { null })
            }
            if (section.products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.shop_empty_section),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CarouselRow(items = section.products, key = { it.slug }) { product ->
                        ProductCard(
                            product = product,
                            onClick = { onProductClick(product.slug) },
                            modifier = Modifier.width(scale.cardWidth),
                        )
                    }
                }
            }
        }
        state.support?.let { support ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(title = stringResource(R.string.shop_contacts))
                    Surface(
                        shape = RoundedCornerShape(scale.radiusMd),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(scale.spaceMd)) {
                            Text(
                                text = stringResource(
                                    R.string.shop_helper,
                                    stringResource(
                                        if (support.helperEnabled) R.string.shop_helper_on else R.string.shop_helper_off,
                                    ),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            support.contacts.forEach { contact ->
                                Text(
                                    text = "${contact.label}: ${contact.value}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = scale.spaceXs),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun sectionTitle(section: ShopSectionContent): String {
    val fallback = section.section.title
    return when (section.section.kind) {
        "categories" -> stringResource(R.string.shop_section_categories)
        "brands" -> stringResource(R.string.shop_section_brands)
        "offers" -> stringResource(R.string.shop_section_offers)
        "newest" -> stringResource(R.string.shop_section_newest)
        "bestsellers" -> stringResource(R.string.shop_section_bestsellers)
        "manual" -> stringResource(R.string.shop_section_manual)
        "category" -> stringResource(R.string.shop_section_category)
        "campaigns" -> stringResource(R.string.shop_section_campaigns)
        "recent" -> stringResource(R.string.shop_section_recent)
        else -> fallback.ifBlank { stringResource(R.string.shop_section_manual) }
    }
}

private fun flatten(category: Category): List<Category> = listOf(category) + category.children.flatMap(::flatten)

@Preview(showBackground = true)
@Composable
private fun ShopScreenPreview() {
    IraniyaraghTheme {
        ShopScreen(
            state = ShopUiState(),
            onRetry = {},
            onProductClick = {},
            onCategoryClick = {},
            onBrandClick = {},
            onSearchClick = {},
        )
    }
}
