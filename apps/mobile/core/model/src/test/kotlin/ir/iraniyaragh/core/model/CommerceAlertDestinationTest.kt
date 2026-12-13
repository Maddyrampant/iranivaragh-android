package ir.iraniyaragh.core.model

import org.junit.Assert.*
import org.junit.Test

class CommerceAlertDestinationTest {
    @Test fun resolvesOnlyExpectedStorefrontDestinations() {
        assertEquals(CommerceAlertDestination.Cart, note("COMMERCE_CART", "/cart").commerceDestination())
        assertEquals(CommerceAlertDestination.Catalog, note("COMMERCE_PRICE", "/catalog").commerceDestination())
        assertEquals(CommerceAlertDestination.Product("ریل-کشو"),
            note("COMMERCE_STOCK", "/products/%D8%B1%DB%8C%D9%84-%DA%A9%D8%B4%D9%88").commerceDestination())
    }

    @Test fun anAlertCannotNavigateToAnExternalOrUnexpectedRoute() {
        listOf("https://iraniyaragh.com/products/a", "//evil.invalid/products/a", "/products/../cart",
            "/products/%2Fadmin", "/products/product%5Cadmin", "/products/abc?next=/admin", "/products/a#section",
            "/cart", "/admin",
        ).forEach { assertNull(note("COMMERCE_PRICE", it).commerceDestination()) }
        assertNull(note("UNRELATED", "/cart").commerceDestination())
        assertNull(note("COMMERCE_CART", "/products/a").commerceDestination())
    }

    @Test fun orderEventsOpenOnlyTheirExpectedInternalOrderRoute() {
        assertEquals(CommerceAlertDestination.Order("ord-42"), note("PAYMENT_VERIFIED", "/orders/ord-42").commerceDestination())
        assertNull(note("PAYMENT_VERIFIED", "/orders/%2Fadmin").commerceDestination())
        assertNull(note("ORDER_CREATED", "/orders/../cart").commerceDestination())
        assertNull(note("COMMERCE_CART", "/orders/ord-42").commerceDestination())
    }

    private fun note(kind: String, path: String) = NotificationItem("n", kind, "fixture", "fixture", path, false, "2026-12-14T01:00Z")
}
