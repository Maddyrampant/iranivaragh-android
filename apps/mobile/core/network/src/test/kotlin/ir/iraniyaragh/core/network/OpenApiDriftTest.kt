package ir.iraniyaragh.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OpenApiDriftTest {
    private val openApi = Json.parseToJsonElement(
        File(System.getProperty("iraniyaragh.openapiFile") ?: error("OpenAPI path was not provided")).readText(),
    ).jsonObject

    @Test
    fun `deployed native operations are present in authoritative OpenAPI`() {
        val paths = normalizedPaths()
        val missing = DEPLOYED_NATIVE_OPERATIONS.filterNot { operation ->
            paths[operation.path]?.jsonObject?.containsKey(operation.method.lowercase()) == true
        }
        assertTrue(
            "Undocumented native operations: ${missing.joinToString { "${it.method} ${it.path}" }}",
            missing.isEmpty(),
        )
    }

    @Test
    fun `native auth remains disabled in deployed contract`() {
        val paths = normalizedPaths()
        val unexpectedlyEnabled = PENDING_NATIVE_AUTH_OPERATIONS.filter { operation ->
            paths[operation.path]?.jsonObject?.containsKey(operation.method.lowercase()) == true
        }
        assertTrue(
            "Native auth must remain disabled until the dedicated customer realm ships: " +
                unexpectedlyEnabled.joinToString { "${it.method} ${it.path}" },
            unexpectedlyEnabled.isEmpty(),
        )
    }

    @Test
    fun `authoritative OpenAPI still declares payment callback`() {
        val paths = normalizedPaths()
        assertTrue(
            "payment callback disappeared from authoritative contract",
            paths["/payments/zarinpal/callback"]?.jsonObject?.containsKey("get") == true,
        )
    }

    private fun normalizedPaths() = (openApi["paths"]?.jsonObject ?: error("OpenAPI paths are missing"))
        .entries
        .associate { (path, operation) -> path.replace(PATH_PARAMETER, "{}") to operation }

    private data class Operation(val method: String, val path: String)

    private companion object {
        private val PATH_PARAMETER = Regex("\\{[^}]+}")

        private fun op(method: String, path: String) = Operation(
            method,
            path.replace(PATH_PARAMETER, "{}"),
        )

        val PENDING_NATIVE_AUTH_OPERATIONS = listOf(
            op("POST", "/auth/native/refresh"),
            op("POST", "/auth/native/logout"),
        )

        val DEPLOYED_NATIVE_OPERATIONS = listOf(
            op("GET", "/catalog/products"),
            op("GET", "/catalog/products/{idOrSlug}"),
            op("GET", "/catalog/categories/tree"),
            op("GET", "/catalog/categories/{id}/filters"),
            op("GET", "/catalog/brands"),
            op("GET", "/catalog/shop"),
            op("GET", "/catalog/homepage-hero"),
            op("GET", "/catalog/homepage-banners"),
            op("GET", "/catalog/homepage-collections"),
            op("GET", "/catalog/storefront-helper"),
            op("GET", "/catalog/storefront-contacts"),
            op("GET", "/search/suggest"),
            op("GET", "/search/products"),
            op("POST", "/search/click"),
            op("GET", "/search/popular"),
            op("POST", "/auth/customer/otp/request"),
            op("POST", "/auth/customer/otp/verify"),
            op("GET", "/auth/me"),
            op("GET", "/auth/sessions"),
            op("DELETE", "/auth/sessions/{sessionId}"),
            op("GET", "/customers/me"),
            op("PUT", "/customers/me"),
            op("PATCH", "/customers/me"),
            op("PUT", "/customers/me/addresses"),
            op("GET", "/wishlist"),
            op("PUT", "/wishlist"),
            op("POST", "/wishlist/merge"),
            op("POST", "/guest-cart/session"),
            op("GET", "/guest-cart"),
            op("POST", "/guest-cart/lines"),
            op("PUT", "/guest-cart/lines/{variantId}"),
            op("DELETE", "/guest-cart/lines/{variantId}"),
            op("GET", "/cart"),
            op("POST", "/cart/lines"),
            op("PUT", "/cart/lines/{variantId}"),
            op("DELETE", "/cart/lines/{variantId}"),
            op("PUT", "/cart/coupon"),
            op("DELETE", "/cart/coupon"),
            op("POST", "/cart/merge-guest"),
            op("POST", "/checkout/preview"),
            op("POST", "/checkout"),
            op("GET", "/orders"),
            op("GET", "/orders/{orderId}"),
            op("POST", "/orders/{orderId}/cancel"),
            op("POST", "/orders/{orderId}/pay"),
            op("GET", "/payments/zarinpal/callback"),
            op("GET", "/notifications/me"),
            op("GET", "/notifications/me/unread-count"),
            op("POST", "/notifications/me/read-all"),
            op("POST", "/notifications/me/{id}/read"),
            op("POST", "/notifications/me/{id}/unread"),
            op("GET", "/customers/me/credit"),
            op("GET", "/customers/me/credit/orders/{orderId}/returns"),
            op("GET", "/customers/me/invoices"),
            op("GET", "/customers/me/invoices/{id}"),
            op("POST", "/customers/me/invoices/{id}/pdf"),
            op("GET", "/customers/me/invoices/{id}/pdf"),
            op("GET", "/blog/posts"),
            op("GET", "/blog/posts/{slug}"),
            op("GET", "/reviews/products/{slug}"),
            op("GET", "/reviews/products/{slug}/me"),
            op("POST", "/reviews/products/{slug}"),
            op("PUT", "/reviews/mine/{id}"),
            op("GET", "/returns/public/config"),
            op("GET", "/custom-doors/visibility"),
            op("GET", "/custom-doors/catalog"),
            op("POST", "/custom-doors/quote-preview"),
            op("GET", "/custom-door-orders"),
            op("GET", "/custom-door-orders/{id}"),
            op("POST", "/custom-door-orders"),
            op("POST", "/custom-door-orders/drafts"),
            op("PUT", "/custom-door-orders/{id}/draft"),
            op("POST", "/custom-door-orders/{id}/submit"),
            op("POST", "/custom-door-orders/{id}/accept"),
            op("POST", "/custom-door-orders/{id}/cancel"),
            op("POST", "/custom-door-orders/{id}/messages"),
            op("POST", "/custom-door-orders/{id}/payment"),
        )
    }
}
