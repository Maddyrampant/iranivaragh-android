package ir.iraniyaragh.core.model

data class OrderTotals(
    val subtotal: Money,
    val discount: Money,
    val shipping: Money,
    val total: Money,
)

data class OrderSummary(
    val id: String,
    val number: String,
    val status: String,
    val latestPaymentStatus: String?,
    val attemptCount: Int,
    val fulfillmentStatus: String?,
    val itemCount: Int,
    val totals: OrderTotals,
    val reservationExpiresAt: String,
    val createdAt: String,
    val updatedAt: String,
)

data class OrderPage(val items: List<OrderSummary>, val page: Int, val perPage: Int, val total: Int, val pages: Int)

data class OrderLine(
    val variantId: String,
    val sku: String,
    val productTitle: String,
    val variantTitle: String?,
    val quantity: Int,
    val unitPrice: Money,
    val lineTotal: Money,
)

data class OrderPayment(
    val id: String,
    val status: String,
    val amount: Money,
    val createdAt: String,
    val updatedAt: String,
)

data class OrderTimelineEntry(
    val domain: String,
    val from: String?,
    val to: String,
    val createdAt: String,
)

data class OrderDetail(
    val id: String,
    val number: String,
    val status: String,
    val latestPaymentStatus: String?,
    val attemptCount: Int,
    val fulfillmentStatus: String?,
    val itemCount: Int,
    val totals: OrderTotals,
    val reservationExpiresAt: String,
    val createdAt: String,
    val updatedAt: String,
    val address: CheckoutAddress?,
    val shippingMethod: String,
    val pricePolicyRevision: String,
    val shippingPolicyRevision: String,
    val items: List<OrderLine>,
    val payments: List<OrderPayment>,
    val timeline: List<OrderTimelineEntry>,
)

data class CancelledOrder(
    val id: String,
    val number: String,
    val status: String,
    val releasedReservations: Int,
    val cancelledAt: String,
)
