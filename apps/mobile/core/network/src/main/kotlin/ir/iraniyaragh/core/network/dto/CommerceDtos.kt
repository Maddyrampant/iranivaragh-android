package ir.iraniyaragh.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CartLineDto(
    val variantId: String,
    val quantity: Int,
    val title: String,
    val sku: String,
    val unitPrice: MoneyDto,
    val lineTotal: MoneyDto,
    val available: Int,
)

@Serializable
data class CartQuoteDto(
    val subtotal: MoneyDto,
    val shipping: MoneyDto,
    val total: MoneyDto,
    val currency: String,
    val pricePolicyRevision: String,
    val quotedAt: String,
)

@Serializable
data class CartPromotionLineDto(
    val promotionId: String,
    val name: String,
    val kind: String,
    val discount: MoneyDto,
    val shippingDiscount: MoneyDto,
)

@Serializable
data class CartCouponErrorDto(
    val code: String,
    val message: String,
)

@Serializable
data class CartPromotionDto(
    val couponCode: String? = null,
    val couponError: CartCouponErrorDto? = null,
    val applied: List<CartPromotionLineDto> = emptyList(),
    val itemDiscount: MoneyDto,
    val payable: MoneyDto,
)

@Serializable
data class CartViewDto(
    val id: String? = null,
    val version: Int,
    val lines: List<CartLineDto> = emptyList(),
    val quote: CartQuoteDto,
    val promotion: CartPromotionDto? = null,
    val updatedAt: String? = null,
)

@Serializable
data class CartDataDto(
    val cart: CartViewDto,
)

@Serializable
data class CartMutationRequestDto(
    val variantId: String,
    val quantity: Int,
)

@Serializable
data class CouponRequestDto(
    val code: String,
)

@Serializable
data class CartMergeWarningDto(
    val variantId: String,
    val code: String,
)

@Serializable
data class CartMergeDataDto(
    val cart: CartViewDto,
    val warnings: List<CartMergeWarningDto> = emptyList(),
)

@Serializable
data class CheckoutAddressDto(
    val provinceCode: String,
    val city: String,
    val address: String,
    val postalCode: String,
    val recipient: String,
    val mobile: String,
    val destination: DeliveryDestinationDto? = null,
)

@Serializable
data class DeliveryDestinationDto(val version: Int, val provinceId: String, val cityId: String)

@Serializable
data class DeliveryCityDto(val id: String, val name: String, val county: String? = null)

@Serializable
data class DeliveryProvinceDto(val id: String, val code: String, val name: String, val cities: List<DeliveryCityDto>)

@Serializable
data class DeliveryGeographyDto(val version: Int, val provinces: List<DeliveryProvinceDto>)

@Serializable
data class CheckoutRequestDto(
    val address: CheckoutAddressDto,
    val shippingQuoteId: String,
)

@Serializable
data class CheckoutPreviewRequestDto(
    val address: CheckoutAddressDto,
)

@Serializable
data class ShippingQuoteDto(
    val quoteId: String,
    val method: String,
    val title: String,
    val amount: MoneyDto,
    val promotionDiscount: MoneyDto? = null,
    val policyRevision: String,
    val pricePolicyRevision: String,
    val cartVersion: Int,
    val expiresAt: String,
    val shippingDiscount: MoneyDto? = null,
)

@Serializable
data class CheckoutPreviewDataDto(
    val cart: CartViewDto,
    val shipping: List<ShippingQuoteDto> = emptyList(),
)

@Serializable
data class CheckoutPromotionDto(
    val promotionId: String,
    val name: String,
    val couponCode: String? = null,
    val discount: MoneyDto,
    val shippingDiscount: MoneyDto,
)

@Serializable
data class CheckoutLineDto(
    val variantId: String,
    val productTitle: String,
    val variantTitle: String? = null,
    val sku: String,
    val quantity: Int,
    val unitPrice: MoneyDto,
    val lineTotal: MoneyDto,
)

@Serializable
data class CheckoutReservationDto(
    val id: String,
    val variantId: String,
    val quantity: Int,
    val expiresAt: String,
)

@Serializable
data class CheckoutOrderDto(
    val id: String,
    val number: String,
    val status: String,
    val items: List<CheckoutLineDto> = emptyList(),
    val subtotal: MoneyDto,
    val discount: MoneyDto,
    val shipping: MoneyDto,
    val total: MoneyDto,
    val promotions: List<CheckoutPromotionDto> = emptyList(),
    val address: CheckoutAddressDto,
    val shippingQuote: ShippingQuoteDto,
    val pricePolicyRevision: String,
    val reservationExpiresAt: String,
    val createdAt: String,
)

@Serializable
data class CheckoutDataDto(
    val order: CheckoutOrderDto,
    val reservations: List<CheckoutReservationDto> = emptyList(),
)

@Serializable
data class OrderTotalsDto(
    val subtotal: MoneyDto,
    val discount: MoneyDto,
    val shipping: MoneyDto,
    val total: MoneyDto,
)

@Serializable
data class OrderPaymentSummaryDto(
    val latestStatus: String? = null,
    val attemptCount: Int,
)

@Serializable
data class OrderSummaryDto(
    val id: String,
    val number: String,
    val status: String,
    val payment: OrderPaymentSummaryDto,
    val fulfillmentStatus: String? = null,
    val itemCount: Int,
    val totals: OrderTotalsDto,
    val reservationExpiresAt: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class OrderListMetaDto(
    val page: Int,
    val perPage: Int,
    val total: Int,
    val pages: Int,
)

@Serializable
data class OrderListDataDto(
    val items: List<OrderSummaryDto> = emptyList(),
    val meta: OrderListMetaDto,
)

@Serializable
data class OrderLineDto(
    val variantId: String,
    val sku: String,
    val productTitle: String,
    val variantTitle: String? = null,
    val quantity: Int,
    val unitPrice: MoneyDto,
    val lineTotal: MoneyDto,
)

@Serializable
data class OrderPaymentDto(
    val id: String,
    val status: String,
    val amount: MoneyDto,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class OrderTimelineDto(
    val domain: String,
    val from: String? = null,
    val to: String,
    val createdAt: String,
)

@Serializable
data class ShippingMethodDto(
    val code: String,
    val title: String,
)

@Serializable
data class OrderDetailDto(
    val id: String,
    val number: String,
    val status: String,
    val payment: OrderPaymentSummaryDto,
    val fulfillmentStatus: String? = null,
    val itemCount: Int,
    val totals: OrderTotalsDto,
    val reservationExpiresAt: String,
    val createdAt: String,
    val updatedAt: String,
    val address: CheckoutAddressDto? = null,
    val shippingMethod: ShippingMethodDto,
    val pricePolicyRevision: String,
    val shippingPolicyRevision: String,
    val items: List<OrderLineDto> = emptyList(),
    val payments: List<OrderPaymentDto> = emptyList(),
    val timeline: List<OrderTimelineDto> = emptyList(),
)

@Serializable
data class OrderDetailDataDto(
    val order: OrderDetailDto,
)

@Serializable
data class OrderCancelDto(
    val id: String,
    val number: String,
    val status: String,
    val releasedReservations: Int,
    val cancelledAt: String,
)

@Serializable
data class OrderCancelDataDto(
    val order: OrderCancelDto,
)

@Serializable
data class PaymentInitiationDto(
    val paymentId: String,
    val status: String,
    val provider: String,
    val amount: MoneyDto,
    val authority: String,
    val redirectUrl: String,
)

@Serializable
data class PaymentInitiationDataDto(
    val payment: PaymentInitiationDto,
)

@Serializable
data class PaymentVerificationDto(
    val paymentId: String,
    val status: String,
    val provider: String,
    val amount: MoneyDto,
    val authority: String,
    val referenceId: String? = null,
    val outcome: String,
    val orderId: String,
    val orderStatus: String,
    val consumedReservations: Int? = null,
    val fulfillmentId: String? = null,
)

@Serializable
data class PaymentVerificationDataDto(
    val verification: PaymentVerificationDto,
)
