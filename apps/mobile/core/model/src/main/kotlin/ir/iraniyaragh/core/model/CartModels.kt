package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppError

data class CartLine(
    val variantId: String,
    val quantity: Int,
    val title: String,
    val sku: String,
    val unitPrice: Money,
    val lineTotal: Money,
    val available: Int,
)

data class CartQuote(
    val subtotal: Money,
    val shipping: Money,
    val total: Money,
    val currency: String,
    val pricePolicyRevision: String,
    val quotedAt: String,
)

data class CartPromotionLine(
    val promotionId: String,
    val name: String,
    val kind: String,
    val discount: Money,
    val shippingDiscount: Money,
)

data class CartCouponError(val code: String, val message: String)

data class CartPromotion(
    val couponCode: String?,
    val couponError: CartCouponError?,
    val applied: List<CartPromotionLine>,
    val itemDiscount: Money,
    val payable: Money,
)

data class CartView(
    val id: String?,
    val version: Int,
    val lines: List<CartLine>,
    val quote: CartQuote,
    val promotion: CartPromotion?,
    val updatedAt: String?,
)

data class CartMergeWarning(val variantId: String, val code: String)

sealed interface CartOutcome {
    data class Updated(
        val cart: CartView,
        val warnings: List<CartMergeWarning> = emptyList(),
    ) : CartOutcome

    data class QuoteChanged(
        val cart: CartView,
        val error: AppError,
    ) : CartOutcome

    data class StockConflict(
        val cart: CartView?,
        val variantId: String?,
        val error: AppError,
    ) : CartOutcome
}
