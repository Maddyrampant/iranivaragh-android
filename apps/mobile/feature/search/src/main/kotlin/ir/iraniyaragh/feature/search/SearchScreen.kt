package ir.iraniyaragh.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.ui.ProductCard
import ir.iraniyaragh.core.ui.ProductCardSkeleton
import ir.iraniyaragh.core.ui.SelectablePillRow

@Composable
fun SearchRoute(
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SearchViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val products = viewModel.products.collectAsLazyPagingItems()
    SearchScreen(
        state = state,
        products = products,
        onQueryChange = viewModel::onQueryChange,
        onSubmit = viewModel::submit,
        onSuggestion = viewModel::selectSuggestion,
        onRetry = products::retry,
        onProductClick = { slug, productId ->
            viewModel.recordClick(productId)
            onProductClick(slug)
        },
        modifier = modifier,
    )
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    products: LazyPagingItems<ProductSummary>,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSuggestion: (String) -> Unit,
    onRetry: () -> Unit,
    onProductClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val focusRequester = remember { FocusRequester() }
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
                OutlinedTextField(
                    value = state.text,
                    onValueChange = onQueryChange,
                    label = { Text(stringResource(R.string.search_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(scale.radiusMd),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    trailingIcon = {
                        if (state.text.isNotBlank()) {
                            IconButton(onClick = {
                                onQueryChange("")
                                focusRequester.requestFocus()
                            }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.search_clear),
                                )
                            }
                        } else {
                            IconButton(onClick = onSubmit) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.search_title),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
                state.error?.let { error ->
                    Text(
                        text = if (error.kind == AppErrorKind.VALIDATION) {
                            stringResource(R.string.search_min_length)
                        } else {
                            errorLabel(error)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = scale.spaceXs),
                    )
                }
                state.correctedQuery?.let { corrected ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(scale.radiusSm),
                        modifier = Modifier.padding(top = scale.spaceSm),
                    ) {
                        Text(
                            text = stringResource(R.string.search_corrected, corrected),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(scale.spaceSm),
                        )
                    }
                }
                if (products.loadState.refresh is LoadState.Error && products.itemCount > 0 &&
                    state.activeQuery.length >= 2
                ) {
                    ErrorRow(
                        message = errorLabel((products.loadState.refresh as LoadState.Error).error),
                        onRetry = onRetry,
                    )
                }
            }
        }
        if (state.activeQuery.length < 2) {
            if (state.popular.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        SectionHeader(title = stringResource(R.string.search_popular))
                        SelectablePillRow(labels = state.popular, onSelect = onSuggestion)
                    }
                }
            }
            if (state.suggestions.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = stringResource(R.string.search_suggestions))
                }
                items(state.suggestions.size) { index ->
                    val product = state.suggestions[index]
                    ProductCard(
                        product = product,
                        onClick = { onSuggestion(product.name) },
                        modifier = Modifier.width(scale.cardWidth),
                    )
                }
            }
        } else {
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
                            title = stringResource(R.string.search_no_results),
                            actionLabel = stringResource(R.string.search_new_search),
                            onAction = {
                                onQueryChange("")
                                focusRequester.requestFocus()
                            },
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
                                onClick = { onProductClick(product.slug, product.id) },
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
}
