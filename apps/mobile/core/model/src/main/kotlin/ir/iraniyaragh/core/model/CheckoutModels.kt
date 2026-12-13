package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppError

data class CheckoutAddress(
    val provinceCode: String,
    val city: String,
    val address: String,
    val postalCode: String,
    val recipient: String,
    val mobile: String,
    val destination: DeliveryDestination? = null,
)

data class DeliveryDestination(val version: Int, val provinceId: String, val cityId: String)
data class DeliveryCity(val id: String, val name: String, val county: String?)
data class DeliveryProvince(val id: String, val code: String, val name: String, val cities: List<DeliveryCity>)
data class DeliveryGeography(val version: Int, val provinces: List<DeliveryProvince>)

data class ShippingQuote(
    val quoteId: String,
    val method: String,
    val title: String,
    val amount: Money,
    val promotionDiscount: Money?,
    val policyRevision: String,
    val pricePolicyRevision: String,
    val cartVersion: Int,
    val expiresAt: String,
    val shippingDiscount: Money? = null,
)

data class CheckoutPreview(
    val cart: CartView,
    val shipping: List<ShippingQuote>,
)

data class CheckoutOrderLine(
    val variantId: String,
    val productTitle: String,
    val variantTitle: String?,
    val sku: String,
    val quantity: Int,
    val unitPrice: Money,
    val lineTotal: Money,
)

data class CheckoutPromotion(
    val promotionId: String,
    val name: String,
    val couponCode: String?,
    val discount: Money,
    val shippingDiscount: Money,
)

data class CheckoutReservation(
    val id: String,
    val variantId: String,
    val quantity: Int,
    val expiresAt: String,
)

sealed interface CheckoutOutcome {
    data class Created(val order: PlacedOrder) : CheckoutOutcome
    data class QuoteChanged(val error: AppError) : CheckoutOutcome
    data class StockConflict(val error: AppError) : CheckoutOutcome
}

data class PlacedOrder(
    val id: String,
    val number: String,
    val status: String,
    val items: List<CheckoutOrderLine>,
    val subtotal: Money,
    val discount: Money,
    val shipping: Money,
    val total: Money,
    val promotions: List<CheckoutPromotion>,
    val address: CheckoutAddress,
    val shippingQuote: ShippingQuote,
    val pricePolicyRevision: String,
    val reservationExpiresAt: String,
    val createdAt: String,
    val reservations: List<CheckoutReservation>,
)
