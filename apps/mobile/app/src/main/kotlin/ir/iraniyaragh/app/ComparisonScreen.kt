package ir.iraniyaragh.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.datastore.SettingsDataStore
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.model.CartOutcome
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.TechnicalComparisonCell
import ir.iraniyaragh.core.model.technicalComparisonRows
import ir.iraniyaragh.core.ui.ImageUrls
import ir.iraniyaragh.core.ui.RemoteImage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

data class ComparisonState(
    val slugs: List<String> = emptyList(),
    val products: List<ProductDetail> = emptyList(),
    val failed: List<String> = emptyList(),
    val loading: Boolean = false,
)
enum class CompareChange { APPLIED, LIMIT, ERROR }

data class QuickCartOptions(val product: ProductSummary, val variants: List<ProductVariant>)

@HiltViewModel
class ComparisonViewModel @Inject constructor(
    private val settings: SettingsDataStore,
    private val catalog: CatalogRepository,
    private val cart: CartRepository,
) : ViewModel() {
    private val current = MutableStateFlow(ComparisonState())
    val state = current.asStateFlow()
    private val attempts = MutableStateFlow(0)
    private val pendingPurchase = MutableStateFlow<String?>(null)
    val pendingProduct = pendingPurchase.asStateFlow()
    private val pendingOptions = MutableStateFlow<QuickCartOptions?>(null)
    val quickCartOptions = pendingOptions.asStateFlow()


    init {
        viewModelScope.launch {
            combine(settings.comparisonSlugs, attempts) { slugs, _ -> slugs }.collectLatest { slugs ->
                if (slugs.isEmpty()) {
                    current.value = ComparisonState()
                    return@collectLatest
                }
                current.value = ComparisonState(slugs = slugs, loading = true)
                val outcomes = coroutineScope {
                    slugs.map { slug -> async { slug to catalog.product(slug) } }.awaitAll()
                }
                current.value = ComparisonState(
                    slugs = slugs,
                    products = outcomes.mapNotNull { (_, result) -> (result as? AppResult.Success)?.data }
                        .distinctBy { it.product.id },
                    failed = outcomes.mapNotNull { (slug, result) -> slug.takeIf { result is AppResult.Failure } },
                )
            }
        }
    }

    fun reload() { attempts.value++ }

    suspend fun addOne(productId: String): ComparisonCartResult {
        val detail = current.value.products.firstOrNull { it.product.id == productId }
            ?: return ComparisonCartResult.Unavailable
        val choice = comparisonPurchaseChoice(detail.variants) as? ComparisonPurchaseChoice.Direct
            ?: return ComparisonCartResult.Unavailable
        if (!pendingPurchase.compareAndSet(null, productId)) return ComparisonCartResult.Busy
        return try { addVariant(choice.variantId) } finally { pendingPurchase.value = null }
    }

    suspend fun addFromHome(product: ProductSummary): ComparisonCartResult {
        if (pendingOptions.value != null || !pendingPurchase.compareAndSet(null, product.id)) {
            return ComparisonCartResult.Busy
        }
        return try {
            val result = catalog.product(product.slug)
            val detail = (result as? AppResult.Success)?.data
                ?.takeIf { it.product.id == product.id } ?: return ComparisonCartResult.Unavailable
            when (val choice = comparisonPurchaseChoice(detail.variants)) {
                is ComparisonPurchaseChoice.Direct -> addVariant(choice.variantId)
                ComparisonPurchaseChoice.Choose -> {
                    pendingOptions.value = QuickCartOptions(detail.product, detail.variants.filter(::canQuickBuy))
                    ComparisonCartResult.Busy
                }
                ComparisonPurchaseChoice.Unavailable -> ComparisonCartResult.Unavailable
            }
        } finally {
            pendingPurchase.value = null
        }
    }

    fun dismissQuickOptions() {
        if (pendingPurchase.value == null) pendingOptions.value = null
    }

    suspend fun chooseQuickOption(variantId: String): ComparisonCartResult {
        val options = pendingOptions.value ?: return ComparisonCartResult.Unavailable
        if (options.variants.none { it.id == variantId }) return ComparisonCartResult.Unavailable
        if (!pendingPurchase.compareAndSet(null, options.product.id)) return ComparisonCartResult.Busy
        return try {
            pendingOptions.value = null
            addVariant(variantId)
        } finally {
            pendingPurchase.value = null
        }
    }

    private suspend fun addVariant(variantId: String): ComparisonCartResult {
        if (cart.cachedCart()?.lines?.any { it.variantId == variantId } == true) {
            return ComparisonCartResult.AlreadyAdded
        }
        return when (val result = cart.add(variantId, 1)) {
            is AppResult.Failure -> ComparisonCartResult.Unavailable
            is AppResult.Success -> when (val outcome = result.data) {
                is CartOutcome.Updated -> when {
                    outcome.cart.lines.none { it.variantId == variantId } -> ComparisonCartResult.Unavailable
                    outcome.warnings.isNotEmpty() -> ComparisonCartResult.CartChanged
                    else -> ComparisonCartResult.Added
                }
                is CartOutcome.QuoteChanged -> ComparisonCartResult.CartChanged
                is CartOutcome.StockConflict -> ComparisonCartResult.Unavailable
            }
        }
    }

    suspend fun toggle(slug: String): CompareChange = try {
        if (settings.toggleComparison(slug)) CompareChange.APPLIED else CompareChange.LIMIT
    } catch (_: IOException) { CompareChange.ERROR }

    suspend fun remove(slug: String): Boolean = try {
        settings.removeComparison(slug)
        true
    } catch (_: IOException) { false }

    suspend fun clearSelection(): Boolean = try {
        settings.clearComparison()
        true
    } catch (_: IOException) { false }
}

@Composable
internal fun ComparisonTray(state: ComparisonState, onOpen: () -> Unit, onClear: () -> Unit) {
    val count = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("fa-IR")) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                state.products.forEach { product ->
                    RemoteImage(
                        url = ImageUrls.preferred(product.product.image?.sources),
                        contentDescription = product.product.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            TextButton(onClick = onClear) { Text(stringResource(R.string.compare_clear)) }
            Button(onClick = onOpen, enabled = state.slugs.size >= 2) {
                Text(stringResource(R.string.compare_count, count.format(state.slugs.size)))
            }
        }
    }
}

@Composable
internal fun ComparisonScreen(
    state: ComparisonState,
    onProduct: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRetry: () -> Unit,
    onAddOne: (String) -> Unit,
    pendingProduct: String?,
    modifier: Modifier = Modifier,
) {
    var differences by rememberSaveable { mutableStateOf(false) }
    val rows = remember(state.products, differences) { technicalComparisonRows(state.products, differences) }
    val horizontal = rememberScrollState()
    LazyColumn(
        modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text(stringResource(R.string.compare_title), style = MaterialTheme.typography.headlineSmall) }
        if (state.loading) item { LoadingRow() }
        if (state.failed.isNotEmpty()) {
            item {
                Text(stringResource(R.string.compare_items_unavailable))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.compare_retry)) }
            }
            items(state.failed) { slug ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(slug, Modifier.weight(1f))
                    TextButton(onClick = { onRemove(slug) }) { Text(stringResource(R.string.compare_remove)) }
                }
            }
        }
        if (!state.loading && state.products.size < 2) item { Text(stringResource(R.string.compare_minimum)) }
        if (state.products.isNotEmpty()) {
            item {
                val productList = state.products
                Row(Modifier.horizontalScroll(horizontal), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    productList.forEach { detail ->
                        Column(Modifier.width(156.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            val product = detail.product
                            RemoteImage(
                                url = ImageUrls.preferred(product.image?.sources),
                                contentDescription = product.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(130.dp),
                            )
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            detail.brandName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            product.startingPrice?.let { PriceText(it.amount) }
                            TextButton(onClick = { onProduct(product.slug) }) {
                                Text(stringResource(R.string.compare_open_product))
                            }
                            when (comparisonPurchaseChoice(detail.variants)) {
                                is ComparisonPurchaseChoice.Direct -> Button(
                                    onClick = { onAddOne(product.id) },
                                    enabled = pendingProduct == null,
                                ) {
                                    Text(stringResource(if (pendingProduct == product.id) R.string.compare_adding else R.string.compare_add))
                                }
                                ComparisonPurchaseChoice.Choose -> TextButton(onClick = { onProduct(product.slug) }) {
                                    Text(stringResource(R.string.compare_choose_variant))
                                }
                                ComparisonPurchaseChoice.Unavailable -> Unit
                            }
                            TextButton(onClick = { onRemove(product.slug) }) {
                                Text(stringResource(R.string.compare_remove))
                            }
                        }
                    }
                }
            }
            if (state.products.size >= 2) {
                item {
                    Text(stringResource(R.string.compare_technical_specs), style = MaterialTheme.typography.titleMedium)
                    FilterChip(selected = differences, onClick = { differences = !differences }, label = {
                        Text(stringResource(R.string.compare_differences_only))
                    })
                }
                if (rows.isEmpty()) item { Text(stringResource(R.string.compare_no_specs)) }
                items(rows, key = { row -> "${row.categoryId}:${row.attributeCode}" }) { row ->
                    Text(row.label, style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(horizontal), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.cells.forEach { value ->
                            val label = when (value) {
                                TechnicalComparisonCell.Missing -> stringResource(R.string.compare_missing)
                                TechnicalComparisonCell.NotComparable -> stringResource(R.string.compare_not_comparable)
                                is TechnicalComparisonCell.Values -> value.labels.joinToString("، ")
                            }
                            Text(label, Modifier.width(156.dp).padding(vertical = 8.dp))
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
