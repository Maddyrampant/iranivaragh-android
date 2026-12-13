package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.CancelledOrder
import ir.iraniyaragh.core.model.CartCouponError
import ir.iraniyaragh.core.model.CartLine
import ir.iraniyaragh.core.model.CartMergeWarning
import ir.iraniyaragh.core.model.CartPromotion
import ir.iraniyaragh.core.model.CartPromotionLine
import ir.iraniyaragh.core.model.CartQuote
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.CheckoutAddress
import ir.iraniyaragh.core.model.DeliveryCity
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.DeliveryGeography
import ir.iraniyaragh.core.model.DeliveryProvince
import ir.iraniyaragh.core.network.dto.DeliveryDestinationDto
import ir.iraniyaragh.core.network.dto.DeliveryGeographyDto
import ir.iraniyaragh.core.model.CheckoutOrderLine
import ir.iraniyaragh.core.model.CheckoutPreview
import ir.iraniyaragh.core.model.CheckoutPromotion
import ir.iraniyaragh.core.model.CheckoutReservation
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.OrderDetail
import ir.iraniyaragh.core.model.OrderLine
import ir.iraniyaragh.core.model.OrderPage
import ir.iraniyaragh.core.model.OrderPayment
import ir.iraniyaragh.core.model.OrderSummary
import ir.iraniyaragh.core.model.OrderTimelineEntry
import ir.iraniyaragh.core.model.OrderTotals
import ir.iraniyaragh.core.model.PaymentInitiation
import ir.iraniyaragh.core.model.PaymentVerification
import ir.iraniyaragh.core.model.PlacedOrder
import ir.iraniyaragh.core.model.ShippingQuote
import ir.iraniyaragh.core.network.dto.CartCouponErrorDto
import ir.iraniyaragh.core.network.dto.CartLineDto
import ir.iraniyaragh.core.network.dto.CartMergeWarningDto
import ir.iraniyaragh.core.network.dto.CartPromotionDto
import ir.iraniyaragh.core.network.dto.CartPromotionLineDto
import ir.iraniyaragh.core.network.dto.CartQuoteDto
import ir.iraniyaragh.core.network.dto.CartViewDto
import ir.iraniyaragh.core.network.dto.CheckoutAddressDto
import ir.iraniyaragh.core.network.dto.CheckoutDataDto
import ir.iraniyaragh.core.network.dto.CheckoutLineDto
import ir.iraniyaragh.core.network.dto.CheckoutOrderDto
import ir.iraniyaragh.core.network.dto.CheckoutPreviewDataDto
import ir.iraniyaragh.core.network.dto.CheckoutPromotionDto
import ir.iraniyaragh.core.network.dto.CheckoutReservationDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.OrderCancelDataDto
import ir.iraniyaragh.core.network.dto.OrderDetailDataDto
import ir.iraniyaragh.core.network.dto.OrderDetailDto
import ir.iraniyaragh.core.network.dto.OrderLineDto
import ir.iraniyaragh.core.network.dto.OrderListDataDto
import ir.iraniyaragh.core.network.dto.OrderPaymentDto
import ir.iraniyaragh.core.network.dto.OrderSummaryDto
import ir.iraniyaragh.core.network.dto.OrderTimelineDto
import ir.iraniyaragh.core.network.dto.OrderTotalsDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDataDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDto
import ir.iraniyaragh.core.network.dto.PaymentVerificationDataDto
import ir.iraniyaragh.core.network.dto.PaymentVerificationDto
import ir.iraniyaragh.core.network.dto.ShippingQuoteDto

internal fun MoneyDto.toDomainOrNull(): Money? {
    if (currency != "IRR") return null
    val value = amount.toBigIntegerOrNull() ?: return null
    if (value.signum() < 0) return null
    return Money(value, currency)
}

internal fun CartLineDto.toDomainOrNull(): CartLine? {
    val unit = unitPrice.toDomainOrNull() ?: return null
    val total = lineTotal.toDomainOrNull() ?: return null
    return CartLine(variantId, quantity, title, sku, unit, total, available)
}

internal fun CartQuoteDto.toDomainOrNull(): CartQuote? {
    if (currency != "IRR") return null
    val sub = subtotal.toDomainOrNull() ?: return null
    val shipping = shipping.toDomainOrNull() ?: return null
    val total = total.toDomainOrNull() ?: return null
    return CartQuote(sub, shipping, total, currency, pricePolicyRevision, quotedAt)
}

internal fun CartCouponErrorDto.toDomain() = CartCouponError(code, message)

internal fun CartPromotionLineDto.toDomainOrNull(): CartPromotionLine? {
    val discount = discount.toDomainOrNull() ?: return null
    val shippingDiscount = shippingDiscount.toDomainOrNull() ?: return null
    return CartPromotionLine(promotionId, name, kind, discount, shippingDiscount)
}

internal fun CartPromotionDto.toDomainOrNull(): CartPromotion? {
    val itemDiscount = itemDiscount.toDomainOrNull() ?: return null
    val payable = payable.toDomainOrNull() ?: return null
    return CartPromotion(
        couponCode = couponCode,
        couponError = couponError?.toDomain(),
        applied = applied.mapNotNull { it.toDomainOrNull() },
        itemDiscount = itemDiscount,
        payable = payable,
    )
}

internal fun CartViewDto.toDomainOrNull(): CartView? {
    val quote = quote.toDomainOrNull() ?: return null
    return CartView(
        id = id,
        version = version,
        lines = lines.mapNotNull { it.toDomainOrNull() },
        quote = quote,
        promotion = promotion?.toDomainOrNull(),
        updatedAt = updatedAt,
    )
}

internal fun CartMergeWarningDto.toDomain() = CartMergeWarning(variantId, code)

internal fun CheckoutAddressDto.toDomain() = CheckoutAddress(
    provinceCode,
    city,
    address,
    postalCode,
    recipient,
    mobile,
    destination?.let { DeliveryDestination(it.version, it.provinceId, it.cityId) },
)

internal fun CheckoutAddress.toDto() = CheckoutAddressDto(
    provinceCode,
    city,
    address,
    postalCode,
    recipient,
    mobile,
    destination?.let { DeliveryDestinationDto(it.version, it.provinceId, it.cityId) },
)

internal fun DeliveryGeographyDto.toDomainOrNull(): DeliveryGeography? {
    if (version < 1 || provinces.isEmpty() || provinces.map { it.id }.toSet().size != provinces.size) return null
    if (provinces.any { province ->
            province.id.isBlank() || province.code.isBlank() || province.name.isBlank() ||
                province.cities.any { it.id.isBlank() || it.name.isBlank() } ||
                province.cities.map { it.id }.toSet().size != province.cities.size
        }) return null
    return DeliveryGeography(version, provinces.map { province ->
        DeliveryProvince(province.id, province.code, province.name, province.cities.map {
            DeliveryCity(it.id, it.name, it.county)
        })
    })
}

internal fun ShippingQuoteDto.toDomainOrNull(): ShippingQuote? {
    val amount = amount.toDomainOrNull() ?: return null
    val discount = promotionDiscount?.let { it.toDomainOrNull() ?: return null }
    val deliveryDiscount = shippingDiscount?.let { it.toDomainOrNull() ?: return null }
    return ShippingQuote(
        quoteId,
        method,
        title,
        amount,
        discount,
        policyRevision,
        pricePolicyRevision,
        cartVersion,
        expiresAt,
        shippingDiscount = deliveryDiscount,
    )
}

internal fun CheckoutPreviewDataDto.toDomainOrNull(): CheckoutPreview? {
    val cart = cart.toDomainOrNull() ?: return null
    return CheckoutPreview(cart, shipping.mapNotNull { it.toDomainOrNull() })
}

internal fun CheckoutLineDto.toOrderLineOrNull(): CheckoutOrderLine? {
    val unit = unitPrice.toDomainOrNull() ?: return null
    val total = lineTotal.toDomainOrNull() ?: return null
    return CheckoutOrderLine(variantId, productTitle, variantTitle, sku, quantity, unit, total)
}

internal fun CheckoutPromotionDto.toDomainOrNull(): CheckoutPromotion? {
    val discount = discount.toDomainOrNull() ?: return null
    val shippingDiscount = shippingDiscount.toDomainOrNull() ?: return null
    return CheckoutPromotion(promotionId, name, couponCode, discount, shippingDiscount)
}

internal fun CheckoutReservationDto.toDomain() = CheckoutReservation(id, variantId, quantity, expiresAt)

internal fun CheckoutOrderDto.toDomainOrNull(
    reservations: List<CheckoutReservationDto> = emptyList(),
): PlacedOrder? {
    val sub = subtotal.toDomainOrNull() ?: return null
    val discount = discount.toDomainOrNull() ?: return null
    val shipping = shipping.toDomainOrNull() ?: return null
    val total = total.toDomainOrNull() ?: return null
    val quote = shippingQuote.toDomainOrNull() ?: return null
    val lines = items.mapNotNull { it.toOrderLineOrNull() }
    if (lines.size != items.size) return null
    val promotions = promotions.mapNotNull { it.toDomainOrNull() }
    if (promotions.size != this.promotions.size) return null
    return PlacedOrder(
        id = id,
        number = number,
        status = status,
        items = lines,
        subtotal = sub,
        discount = discount,
        shipping = shipping,
        total = total,
        promotions = promotions,
        address = address.toDomain(),
        shippingQuote = quote,
        pricePolicyRevision = pricePolicyRevision,
        reservationExpiresAt = reservationExpiresAt,
        createdAt = createdAt,
        reservations = reservations.map { it.toDomain() },
    )
}

internal fun CheckoutDataDto.toDomainOrNull(): PlacedOrder? = order.toDomainOrNull(reservations)

internal fun OrderTotalsDto.toDomainOrNull(): OrderTotals? {
    val sub = subtotal.toDomainOrNull() ?: return null
    val discount = discount.toDomainOrNull() ?: return null
    val shipping = shipping.toDomainOrNull() ?: return null
    val total = total.toDomainOrNull() ?: return null
    return OrderTotals(sub, discount, shipping, total)
}

internal fun OrderSummaryDto.toDomainOrNull(): OrderSummary? {
    val totals = totals.toDomainOrNull() ?: return null
    return OrderSummary(
        id,
        number,
        status,
        payment.latestStatus,
        payment.attemptCount,
        fulfillmentStatus,
        itemCount,
        totals,
        reservationExpiresAt,
        createdAt,
        updatedAt,
    )
}

internal fun OrderListDataDto.toDomainOrNull(): OrderPage? {
    val mapped = items.mapNotNull { it.toDomainOrNull() }
    if (mapped.size != items.size) return null
    return OrderPage(mapped, meta.page, meta.perPage, meta.total, meta.pages)
}

internal fun OrderLineDto.toDomainOrNull(): OrderLine? {
    val unit = unitPrice.toDomainOrNull() ?: return null
    val total = lineTotal.toDomainOrNull() ?: return null
    return OrderLine(variantId, sku, productTitle, variantTitle, quantity, unit, total)
}

internal fun OrderPaymentDto.toDomainOrNull(): OrderPayment? {
    val amount = amount.toDomainOrNull() ?: return null
    return OrderPayment(id, status, amount, createdAt, updatedAt)
}

internal fun OrderTimelineDto.toDomain() = OrderTimelineEntry(domain, from, to, createdAt)

internal fun OrderDetailDto.toDomainOrNull(): OrderDetail? {
    val totals = totals.toDomainOrNull() ?: return null
    val lines = items.mapNotNull { it.toDomainOrNull() }
    if (lines.size != items.size) return null
    val payments = payments.mapNotNull { it.toDomainOrNull() }
    if (payments.size != this.payments.size) return null
    return OrderDetail(
        id = id,
        number = number,
        status = status,
        latestPaymentStatus = payment.latestStatus,
        attemptCount = payment.attemptCount,
        fulfillmentStatus = fulfillmentStatus,
        itemCount = itemCount,
        totals = totals,
        reservationExpiresAt = reservationExpiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        address = address?.toDomain(),
        shippingMethod = shippingMethod.title,
        pricePolicyRevision = pricePolicyRevision,
        shippingPolicyRevision = shippingPolicyRevision,
        items = lines,
        payments = payments,
        timeline = timeline.map { it.toDomain() },
    )
}

internal fun OrderDetailDataDto.toDomainOrNull(): OrderDetail? = order.toDomainOrNull()

internal fun OrderCancelDataDto.toDomain() = CancelledOrder(
    order.id,
    order.number,
    order.status,
    order.releasedReservations,
    order.cancelledAt,
)

internal fun PaymentInitiationDto.toDomainOrNull(): PaymentInitiation? {
    val amount = amount.toDomainOrNull() ?: return null
    return PaymentInitiation(paymentId, status, provider, amount, authority, redirectUrl)
}

internal fun PaymentVerificationDto.toDomainOrNull(): PaymentVerification? {
    val amount = amount.toDomainOrNull() ?: return null
    return PaymentVerification(
        paymentId,
        status,
        provider,
        amount,
        authority,
        referenceId,
        outcome,
        orderId,
        orderStatus,
        consumedReservations,
        fulfillmentId,
    )
}

internal fun PaymentInitiationDataDto.toDomainOrNull(): PaymentInitiation? = payment.toDomainOrNull()

internal fun PaymentVerificationDataDto.toDomainOrNull(): PaymentVerification? = verification.toDomainOrNull()
