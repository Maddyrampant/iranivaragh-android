package ir.iraniyaragh.feature.product

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.ProductComplementsRepository
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.ui.CarouselRow
import ir.iraniyaragh.core.ui.ProductCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class ProductComplementsUi(val productId: String, val items: List<ProductSummary>)

@HiltViewModel
class ProductComplementsViewModel @Inject constructor(
    private val repository: ProductComplementsRepository,
) : ViewModel() {
    private val loaded = MutableStateFlow<ProductComplementsUi?>(null)
    val state = loaded.asStateFlow()

    suspend fun load(product: ProductSummary) {
        loaded.value = null
        val result = repository.complements(product.id, product.slug)
        if (result is AppResult.Success) loaded.value = ProductComplementsUi(product.id, result.data)
    }
}

@Composable
internal fun ProductComplementsPanel(product: ProductSummary, onProductClick: (String) -> Unit) {
    val model: ProductComplementsViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val scale = designScale()
    LaunchedEffect(product.id, product.slug) { model.load(product) }
    val items = state?.takeIf { it.productId == product.id }?.items.orEmpty()
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
        SectionHeader(title = stringResource(R.string.product_complements))
        CarouselRow(items = items, key = { it.id }) { item ->
            ProductCard(
                product = item,
                onClick = { onProductClick(item.slug) },
                modifier = Modifier.width(scale.cardWidth),
            )
        }
    }
}
