package ir.iraniyaragh.feature.home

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
import androidx.compose.foundation.lazy.grid.items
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
import ir.iraniyaragh.core.model.HomeContent
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.ui.BannerCard
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.ProductCard
import ir.iraniyaragh.core.ui.SelectablePill

@Composable
fun HomeRoute(
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onShopClick: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickCart: ((ProductSummary) -> Unit)? = null,
    pendingCartProduct: String? = null,
) {
    val viewModel: HomeViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onRetry = viewModel::load,
        onProductClick = onProductClick,
        onCategoryClick = onCategoryClick,
        onBrandClick = onBrandClick,
        onSearchClick = onSearchClick,
        onShopClick = onShopClick,
        modifier = modifier,
        onQuickCart = onQuickCart,
        pendingCartProduct = pendingCartProduct,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRetry: () -> Unit,
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onShopClick: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickCart: ((ProductSummary) -> Unit)? = null,
    pendingCartProduct: String? = null,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val content = state.content
        when {
            content != null -> HomeContentList(
                content = content,
                state = state,
                onRetry = onRetry,
                onProductClick = onProductClick,
                onCategoryClick = onCategoryClick,
                onBrandClick = onBrandClick,
                onShopClick = onShopClick,
                onQuickCart = onQuickCart,
                pendingCartProduct = pendingCartProduct,
            )
            state.error != null -> ErrorRow(message = errorLabel(state.error), onRetry = onRetry)
            state.isLoading -> LoadingRow()
            else -> EmptyState(
                title = stringResource(R.string.home_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onRetry,
            )
        }
    }
}

@Composable
private fun HomeContentList(
    content: HomeContent,
    state: HomeUiState,
    onRetry: () -> Unit,
    onProductClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    onShopClick: () -> Unit,
    onQuickCart: ((ProductSummary) -> Unit)?,
    pendingCartProduct: String?,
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
                if (state.showingCachedContent) NoticeCard(stringResource(R.string.home_cached_notice))
                state.error?.let {
                    ErrorRow(
                        message = errorLabel(it, stringResource(ir.iraniyaragh.core.designsystem.R.string.error_partial)),
                        onRetry = onRetry,
                    )
                }
            }
        }
        if (content.hero.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                CarouselRow(
                    items = content.hero,
                    showIndicators = true,
                    key = { it.id },
                ) { banner ->
                    BannerCard(
                        banner = banner,
                        onClick = onShopClick,
                        modifier = Modifier.width(scale.bannerWidth).height(scale.bannerHeight),
                    )
                }
            }
        }
        if (content.categories.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.section_categories),
                        subtitle = stringResource(R.string.home_categories_subtitle),
                    )
                    CarouselRow(items = content.categories, key = { it.id }) { category ->
                        SelectablePill(label = category.name, onClick = { onCategoryClick(category.id) })
                    }
                }
            }
        }
        if (content.brands.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.section_brands),
                        subtitle = stringResource(R.string.home_brands_subtitle),
                    )
                    CarouselRow(items = content.brands, key = { it.id }) { brand ->
                        SelectablePill(label = brand.name, onClick = { onBrandClick(brand.id) })
                    }
                }
            }
        }
        if (content.featuredProducts.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.section_featured),
                        actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.view_all),
                        onAction = onShopClick,
                    )
                    CarouselRow(items = content.featuredProducts, key = { it.slug }) { product ->
                        ProductCard(
                            product = product,
                            onClick = { onProductClick(product.slug) },
                            modifier = Modifier.width(scale.cardWidth),
                            onQuickCart = onQuickCart?.let { add -> { add(product) } },
                            quickCartBusy = pendingCartProduct == product.id,
                            quickCartEnabled = pendingCartProduct == null,
                        )
                    }
                }
            }
        }
        if (content.newArrivals.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(
                    title = stringResource(R.string.section_new_arrivals),
                    actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.view_all),
                    onAction = onShopClick,
                )
            }
            items(content.newArrivals.size) { index ->
                val product = content.newArrivals[index]
                ProductCard(
                    product = product,
                    onClick = { onProductClick(product.slug) },
                    modifier = Modifier.fillMaxWidth(),
                    onQuickCart = onQuickCart?.let { add -> { add(product) } },
                    quickCartBusy = pendingCartProduct == product.id,
                    quickCartEnabled = pendingCartProduct == null,
                )
            }
        }
        val hasContent = content.hero.isNotEmpty() || content.categories.isNotEmpty() ||
            content.brands.isNotEmpty() || content.featuredProducts.isNotEmpty() ||
            content.newArrivals.isNotEmpty()
        if (!hasContent) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    title = stringResource(R.string.home_empty),
                    actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                    onAction = onRetry,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    IraniyaraghTheme {
        HomeScreen(
            state = HomeUiState(),
            onRetry = {},
            onProductClick = {},
            onCategoryClick = {},
            onBrandClick = {},
            onSearchClick = {},
            onShopClick = {},
        )
    }
}
