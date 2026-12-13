package ir.iraniyaragh.app

import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.StockStatus

internal sealed interface ComparisonPurchaseChoice {
    data class Direct(val variantId: String) : ComparisonPurchaseChoice
    data object Choose : ComparisonPurchaseChoice
    data object Unavailable : ComparisonPurchaseChoice
}

enum class ComparisonCartResult { Added, AlreadyAdded, CartChanged, Unavailable, Busy }

internal fun comparisonPurchaseChoice(variants: List<ProductVariant>): ComparisonPurchaseChoice {
    val active = variants.filter { it.isActive }
    val purchasable = active.filter {
        it.id.isNotBlank() && it.stockStatus in setOf(StockStatus.IN_STOCK, StockStatus.LOW_STOCK)
    }
    return when {
        purchasable.isEmpty() -> ComparisonPurchaseChoice.Unavailable
        active.size == 1 -> ComparisonPurchaseChoice.Direct(purchasable.single().id)
        else -> ComparisonPurchaseChoice.Choose
    }
}
