package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.network.dto.CartQuoteDto
import ir.iraniyaragh.core.network.dto.CartViewDto
import ir.iraniyaragh.core.network.dto.CheckoutAddressDto
import ir.iraniyaragh.core.network.dto.CheckoutDataDto
import ir.iraniyaragh.core.network.dto.CheckoutOrderDto
import ir.iraniyaragh.core.network.dto.CheckoutReservationDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDataDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDto
import ir.iraniyaragh.core.network.dto.PaymentVerificationDataDto
import ir.iraniyaragh.core.network.dto.PaymentVerificationDto
import ir.iraniyaragh.core.network.dto.ShippingQuoteDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

class CommerceMappersTest {
    @Test
    fun `checkout address keeps versioned destination in both directions`() {
        val destination = ir.iraniyaragh.core.network.dto.DeliveryDestinationDto(9, "province-1", "city-2")
        val dto = CheckoutAddressDto("TEH", "Tehran", "Address", "1234567890", "Recipient", "+989120000000", destination)
        assertEquals(destination, dto.toDomain().toDto().destination)
        assertNull(dto.copy(destination = null).toDomain().toDto().destination)
    }

    @Test
    fun `destinations with duplicate city IDs are rejected`() {
        val city = ir.iraniyaragh.core.network.dto.DeliveryCityDto("city-1", "Tehran")
        val province = ir.iraniyaragh.core.network.dto.DeliveryProvinceDto("p1", "TEH", "Tehran", listOf(city, city))
        assertNull(ir.iraniyaragh.core.network.dto.DeliveryGeographyDto(2, listOf(province)).toDomainOrNull())
        val valid = ir.iraniyaragh.core.network.dto.DeliveryGeographyDto(2, listOf(province.copy(cities = listOf(city))))
        assertEquals("city-1", valid.toDomainOrNull()?.provinces?.single()?.cities?.single()?.id)
    }

    @Test
    fun `money mapper accepts integer IRR and rejects invalid values`() {
        val valid = MoneyDto("123450").toDomainOrNull()
        assertEquals(BigInteger("123450"), valid?.amount)
        assertEquals("IRR", valid?.currency)
        assertNull(MoneyDto("-1").toDomainOrNull())
        assertNull(MoneyDto("1.5").toDomainOrNull())
        assertNull(MoneyDto("1000", "USD").toDomainOrNull())
    }

    @Test
    fun `checkout data mapper preserves envelope reservations`() {
        val mapped = checkoutData().toDomainOrNull()

        assertTrue(mapped != null)
        assertEquals(1, mapped!!.reservations.size)
        assertEquals("reservation-1", mapped.reservations.first().id)
        assertEquals(BigInteger("150000"), mapped.total.amount)
    }

    @Test
    fun `payment data mappers unwrap nested envelopes`() {
        val initiation = PaymentInitiationDataDto(
            payment = PaymentInitiationDto(
                paymentId = "payment-1",
                status = "PENDING",
                provider = "zarinpal",
                amount = MoneyDto("150000"),
                authority = "authority-1",
                redirectUrl = "https://sandbox.zarinpal.com/pg/StartPay/authority-1",
            ),
        ).toDomainOrNull()

        val verification = PaymentVerificationDataDto(
            verification = PaymentVerificationDto(
                paymentId = "payment-1",
                status = "VERIFIED",
                provider = "zarinpal",
                amount = MoneyDto("150000"),
                authority = "authority-1",
                outcome = "VERIFIED",
                orderId = "order-1",
                orderStatus = "PAID",
            ),
        ).toDomainOrNull()

        assertEquals("authority-1", initiation?.authority)
        assertEquals("VERIFIED", verification?.outcome)
        assertEquals("order-1", verification?.orderId)
    }

    @Test
    fun `commerce error classification separates conflicts from uncertainty`() {
        assertTrue(AppError(AppErrorKind.CONFLICT, code = "SHIPPING_QUOTE_CHANGED").isQuoteChanged())
        assertTrue(AppError(AppErrorKind.CONFLICT, code = "INSUFFICIENT_STOCK").isStockConflict())
        assertTrue(AppError(AppErrorKind.CONFLICT, code = "COUPON_EXPIRED").isCouponRejection())
        assertTrue(AppError(AppErrorKind.OFFLINE).isUncertain())
        assertTrue(!AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST").isUncertain())
    }

    private fun checkoutData() = CheckoutDataDto(
        order = CheckoutOrderDto(
            id = "order-1",
            number = "IR-1",
            status = "PENDING_PAYMENT",
            items = emptyList(),
            subtotal = MoneyDto("140000"),
            discount = MoneyDto("0"),
            shipping = MoneyDto("10000"),
            total = MoneyDto("150000"),
            promotions = emptyList(),
            address = CheckoutAddressDto("TEH", "Tehran", "Address", "1234567890", "Recipient", "+989120000000"),
            shippingQuote = ShippingQuoteDto(
                quoteId = "quote-1",
                method = "STANDARD",
                title = "Standard",
                amount = MoneyDto("10000"),
                policyRevision = "shipping-1",
                pricePolicyRevision = "price-1",
                cartVersion = 1,
                expiresAt = "2026-11-29T10:00:00Z",
            ),
            pricePolicyRevision = "price-1",
            reservationExpiresAt = "2026-11-29T10:15:00Z",
            createdAt = "2026-11-29T10:00:00Z",
        ),
        reservations = listOf(
            CheckoutReservationDto("reservation-1", "variant-1", 1, "2026-11-29T10:15:00Z"),
        ),
    )

    private fun cartView() = CartViewDto(
        version = 1,
        quote = CartQuoteDto(
            subtotal = MoneyDto("140000"),
            shipping = MoneyDto("10000"),
            total = MoneyDto("150000"),
            currency = "IRR",
            pricePolicyRevision = "price-1",
            quotedAt = "2026-11-29T10:00:00Z",
        ),
    )
}
