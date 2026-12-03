package ir.iraniyaragh.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.SelectablePill

@Composable
fun CategoriesRoute(
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: CategoriesViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CategoriesScreen(
        state = state,
        onRetry = viewModel::load,
        onCategoryClick = onCategoryClick,
        onBrandClick = onBrandClick,
        modifier = modifier,
    )
}

@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    onRetry: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onBrandClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    var query by remember { mutableStateOf("") }
    val visibleCategories = remember(state.categories, query) {
        filterCategories(state.categories, query)
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = scale.contentPadding,
            end = scale.contentPadding,
            top = scale.spaceSm,
            bottom = scale.spaceXl,
        ),
        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.categories_title),
                subtitle = stringResource(R.string.categories_intro),
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.categories_search_label)) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.categories_search_clear),
                            )
                        }
                    }
                },
            )
        }
        if (state.isLoading && !state.hasLoaded) {
            item { LoadingRow(compact = true) }
        }
        state.error?.let { error ->
            item {
                ErrorRow(
                    message = errorLabel(error, stringResource(R.string.categories_error)),
                    onRetry = onRetry,
                )
            }
        }
        state.partialFailure?.let { error ->
            item {
                ErrorRow(
                    message = errorLabel(error, stringResource(R.string.categories_partial_error)),
                    onRetry = onRetry,
                )
            }
        }
        if (!state.isLoading && visibleCategories.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(
                        if (query.isBlank()) R.string.categories_empty else R.string.categories_search_empty,
                    ),
                    actionLabel = if (query.isNotBlank()) stringResource(R.string.categories_search_clear) else null,
                    onAction = if (query.isNotBlank()) ({ query = "" }) else null,
                )
            }
        } else {
            items(visibleCategories, key = { it.id }) { category ->
                CategoryCard(
                    category = category,
                    onCategoryClick = onCategoryClick,
                )
            }
        }
        if (state.brands.isNotEmpty()) {
            item {
                BrandSection(brands = state.brands, onBrandClick = onBrandClick)
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    onCategoryClick: (String) -> Unit,
) {
    val scale = designScale()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCategoryClick(category.id) },
    ) {
        Column(
            modifier = Modifier.padding(scale.spaceMd),
            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.List,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(scale.spaceLg),
                )
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.categories_view_products),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (category.children.isNotEmpty()) {
                CarouselRow(
                    items = category.children,
                    key = { it.id },
                ) { child ->
                    SelectablePill(
                        label = child.name,
                        onClick = { onCategoryClick(child.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandSection(
    brands: List<Brand>,
    onBrandClick: (String) -> Unit,
) {
    val scale = designScale()
    Column(verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
        SectionHeader(
            title = stringResource(R.string.categories_brands_title),
            subtitle = stringResource(R.string.categories_brands_subtitle),
        )
        CarouselRow(items = brands, key = { it.id }) { brand ->
            SelectablePill(
                label = brand.name,
                onClick = { onBrandClick(brand.id) },
            )
        }
    }
}
