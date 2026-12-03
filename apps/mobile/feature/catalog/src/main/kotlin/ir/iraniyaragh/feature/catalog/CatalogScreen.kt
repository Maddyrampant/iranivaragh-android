package ir.iraniyaragh.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.ProductCard
import ir.iraniyaragh.core.ui.ProductCardSkeleton

@Composable
fun CatalogRoute(
    categoryId: String?,
    brandId: String?,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: CatalogViewModel = hiltViewModel()
    LaunchedEffect(categoryId, brandId) { viewModel.setScope(categoryId, brandId) }
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val products = viewModel.products.collectAsLazyPagingItems()
    CatalogScreen(
        query = query,
        state = state,
        products = products,
        onSort = viewModel::setSort,
        onToggleAvailable = viewModel::toggleAvailable,
        onToggleDiscounted = viewModel::toggleDiscounted,
        onToggleAttribute = viewModel::toggleAttribute,
        onClearFilters = viewModel::clearFilters,
        onRetryFilters = viewModel::retryFilters,
        onRetry = products::retry,
        onProductClick = onProductClick,
        modifier = modifier,
    )
}

@Composable
fun CatalogScreen(
    query: ProductQuery,
    state: CatalogUiState,
    products: LazyPagingItems<ProductSummary>,
    onSort: (String, String?) -> Unit,
    onToggleAvailable: () -> Unit,
    onToggleDiscounted: () -> Unit,
    onToggleAttribute: (String, String) -> Unit,
    onClearFilters: () -> Unit,
    onRetryFilters: () -> Unit,
    onRetry: () -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    var filtersExpanded by remember { mutableStateOf(false) }
    val appliedFilterCount = (if (query.available == true) 1 else 0) +
        (if (query.discounted == true) 1 else 0) + query.attributes.size
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = scale.gridMinWidth),
        contentPadding = PaddingValues(
            horizontal = scale.contentPadding,
            vertical = scale.spaceSm,
        ),
        horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        modifier = modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                SectionHeader(
                    title = stringResource(R.string.catalog_title),
                    subtitle = stringResource(R.string.catalog_filter_title),
                    actionLabel = if (appliedFilterCount > 0) stringResource(R.string.catalog_clear_filters) else null,
                    onAction = if (appliedFilterCount > 0) onClearFilters else null,
                )
                FilterRow(
                    query = query,
                    state = state,
                    appliedFilterCount = appliedFilterCount,
                    expanded = filtersExpanded,
                    onToggleExpanded = { filtersExpanded = !filtersExpanded },
                    onSort = onSort,
                    onToggleAvailable = onToggleAvailable,
                    onToggleDiscounted = onToggleDiscounted,
                    onToggleAttribute = onToggleAttribute,
                    onClearFilters = onClearFilters,
                    onRetryFilters = onRetryFilters,
                )
                if (products.loadState.refresh is LoadState.Error && products.itemCount > 0) {
                    ErrorRow(
                        message = errorLabel((products.loadState.refresh as LoadState.Error).error),
                        onRetry = onRetry,
                    )
                }
            }
        }
        when {
            products.loadState.refresh is LoadState.Loading && products.itemCount == 0 -> {
                item(span = { GridItemSpan(maxLineSpan) }) { LoadingRow(compact = true) }
                repeat(6) {
                    item { ProductCardSkeleton(Modifier.fillMaxWidth()) }
                }
            }
            products.loadState.refresh is LoadState.Error && products.itemCount == 0 -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ErrorRow(
                        message = errorLabel((products.loadState.refresh as LoadState.Error).error),
                        onRetry = onRetry,
                    )
                }
            }
            products.itemCount == 0 -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = stringResource(R.string.catalog_no_results),
                        actionLabel = stringResource(R.string.catalog_clear_filters),
                        onAction = onClearFilters,
                    )
                }
            }
            else -> {
                items(count = products.itemCount) { index ->
                    val product = products[index]
                    if (product == null) {
                        ProductCardSkeleton(Modifier.fillMaxWidth())
                    } else {
                        ProductCard(
                            product = product,
                            onClick = { onProductClick(product.slug) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (products.loadState.append is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LoadingRow(
                            label = stringResource(ir.iraniyaragh.core.designsystem.R.string.loading_more),
                            compact = true,
                        )
                    }
                }
                if (products.loadState.append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorRow(
                            message = errorLabel((products.loadState.append as LoadState.Error).error),
                            onRetry = onRetry,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    query: ProductQuery,
    state: CatalogUiState,
    appliedFilterCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSort: (String, String?) -> Unit,
    onToggleAvailable: () -> Unit,
    onToggleDiscounted: () -> Unit,
    onToggleAttribute: (String, String) -> Unit,
    onClearFilters: () -> Unit,
    onRetryFilters: () -> Unit,
) {
    val scale = designScale()
    Column(Modifier.padding(vertical = scale.spaceSm)) {
        FilterChipGroup(
            title = stringResource(R.string.catalog_sort_title),
            chips = listOf(
                FilterChipItem(stringResource(R.string.catalog_sort_newest), query.sortBy == "createdAt") { onSort("createdAt", "desc") },
                FilterChipItem(stringResource(R.string.catalog_sort_popular), query.sortBy == "popular") { onSort("popular", "desc") },
                FilterChipItem(stringResource(R.string.catalog_sort_price_asc), query.sortBy == "price" && query.sortDir == "asc") { onSort("price", "asc") },
                FilterChipItem(stringResource(R.string.catalog_sort_price_desc), query.sortBy == "price" && query.sortDir == "desc") { onSort("price", "desc") },
                FilterChipItem(stringResource(R.string.catalog_sort_name), query.sortBy == "name") { onSort("name", "asc") },
            ),
        )
        FilterChip(
            selected = expanded,
            onClick = onToggleExpanded,
            label = {
                Text(
                    if (appliedFilterCount > 0) {
                        stringResource(R.string.catalog_filters_with_count, appliedFilterCount)
                    } else {
                        stringResource(R.string.catalog_filter_title)
                    },
                )
            },
            modifier = Modifier.padding(top = scale.spaceXs),
        )
        if (expanded) {
            FilterChipGroup(
                title = stringResource(R.string.catalog_filter_title),
                chips = listOf(
                    FilterChipItem(stringResource(R.string.catalog_available), query.available == true, onToggleAvailable),
                    FilterChipItem(stringResource(R.string.catalog_discounted), query.discounted == true, onToggleDiscounted),
                    FilterChipItem(stringResource(R.string.catalog_clear_filters), false, onClearFilters),
                ),
            )
            if (state.isLoadingFilters) LoadingRow(compact = true)
            state.filterError?.let { ErrorRow(message = errorLabel(it), onRetry = onRetryFilters) }
            state.filters.attributes.forEach { attribute ->
                FilterChipGroup(
                    title = attribute.name,
                    chips = attribute.options.map { option ->
                        FilterChipItem(option.label, query.attributes[attribute.code] == option.code) {
                            onToggleAttribute(attribute.code, option.code)
                        }
                    },
                )
            }
        }
    }
}

private data class FilterChipItem(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun FilterChipGroup(title: String, chips: List<FilterChipItem>) {
    val scale = designScale()
    Column(Modifier.padding(bottom = scale.spaceSm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CarouselRow(
            items = chips,
            modifier = Modifier.padding(top = scale.spaceXs),
            key = { it.label },
        ) { chip ->
            FilterChip(
                selected = chip.selected,
                onClick = chip.onClick,
                label = { Text(chip.label) },
            )
        }
    }
}
