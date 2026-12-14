package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

data class TradeQuickLine(val sku: String, val quantity: Int)
enum class TradeQuickStatus { READY, SKU_UNAVAILABLE, INSUFFICIENT_STOCK, CART_QUANTITY_LIMIT }
data class TradeQuickPricedLine(
    val sku: String,
    val quantity: Int,
    val status: TradeQuickStatus,
    val available: Int?,
    val unitPrice: Money?,
    val projectedLineTotal: Money?,
)
data class TradeQuickPreview(
    val requested: List<TradeQuickLine>,
    val lines: List<TradeQuickPricedLine>,
    val previewKey: String?,
    val itemSubtotal: Money?,
    val cartPayable: Money?,
) {
    val canAdd: Boolean get() = previewKey != null && itemSubtotal != null && cartPayable != null &&
        lines.isNotEmpty() && lines.all { it.status == TradeQuickStatus.READY }
}

interface TradeQuickOrderRepository {
    suspend fun preview(lines: List<TradeQuickLine>): AppResult<TradeQuickPreview>
    suspend fun add(preview: TradeQuickPreview): AppResult<CartView>
}
