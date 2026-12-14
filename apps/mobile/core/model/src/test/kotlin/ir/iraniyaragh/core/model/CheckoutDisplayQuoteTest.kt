package ir.iraniyaragh.core.model

import java.math.BigInteger
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CheckoutDisplayQuoteTest {
    private val now = Instant.parse("2026-12-13T00:00:00Z")
    private val base = CartView("cart", 3, emptyList(), CartQuote(money(210000010), money(0), money(1), "IRR", "p", now.toString()), null, null)
    private val quote = ShippingQuote("q", "PICKUP", "method", money(700000), money(710000), "s", "p", 3,
        "2026-12-13T00:10:00Z", money(700000))

    @Test fun `uses selected server totals instead of stale cart total and keeps item and shipping discounts separate`() {
        val view = checkoutDisplayQuote(base, quote, now)
        assertEquals(BigInteger.ZERO, view?.shippingAfterDiscount)
        assertEquals(BigInteger.valueOf(700000), view?.shippingDiscount)
        assertEquals(BigInteger.valueOf(10000), view?.itemsDiscount)
        assertEquals(BigInteger.valueOf(210000010 - 10000), view?.payable)
    }

    @Test fun `fails closed for stale quote cart version and inconsistent discount`() {
        assertNull(checkoutDisplayQuote(base, quote, Instant.parse(quote.expiresAt)))
        assertNull(checkoutDisplayQuote(base, quote.copy(cartVersion = 4), now))
        assertNull(checkoutDisplayQuote(base, quote.copy(shippingDiscount = money(701000)), now))
        assertNull(checkoutDisplayQuote(base, quote.copy(promotionDiscount = money(0)), now))
    }

    private fun money(amount: Long) = Money(BigInteger.valueOf(amount))
}
