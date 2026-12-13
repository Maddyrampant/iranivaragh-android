package ir.iraniyaragh.core.model

import java.math.BigInteger
import java.time.Instant

/** Display projection from the exact selected server quote, not price or promotion eligibility. */
data class CheckoutDisplayQuote(
    val shippingBeforeDiscount: BigInteger,
    val shippingDiscount: BigInteger,
    val itemsDiscount: BigInteger,
    val shippingAfterDiscount: BigInteger,
    val payable: BigInteger,
)

fun checkoutDisplayQuote(cart: CartView, selected: ShippingQuote, now: Instant): CheckoutDisplayQuote? {
    if (cart.id.isNullOrBlank() || selected.cartVersion != cart.version) return null
    val expiry = runCatching { Instant.parse(selected.expiresAt) }.getOrNull() ?: return null
    if (!expiry.isAfter(now)) return null
    val amounts = listOfNotNull(cart.quote.subtotal, selected.amount, selected.promotionDiscount, selected.shippingDiscount)
    if (amounts.any { it.currency != "IRR" || it.amount.signum() < 0 }) return null
    val subtotal = cart.quote.subtotal.amount
    val gross = selected.amount.amount
    val allDiscount = selected.promotionDiscount?.amount ?: BigInteger.ZERO
    val shippingDiscount = selected.shippingDiscount?.amount ?: BigInteger.ZERO
    val itemsDiscount = allDiscount - shippingDiscount
    if (shippingDiscount > gross || itemsDiscount.signum() < 0 || itemsDiscount > subtotal) return null
    return CheckoutDisplayQuote(gross, shippingDiscount, itemsDiscount, gross - shippingDiscount, subtotal + gross - allDiscount)
}
