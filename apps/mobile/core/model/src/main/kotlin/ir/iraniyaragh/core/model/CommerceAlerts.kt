package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import java.net.URI

enum class CommerceWatchKind { STOCK, PRICE }

data class CommerceWatch(val variantId: String, val kind: CommerceWatchKind)
data class CommerceAlertAvailability(val stock: Boolean, val price: Boolean, val cart: Boolean)
data class CommerceAlertPreferences(
    val available: CommerceAlertAvailability,
    val cart: Boolean,
    val watches: Set<CommerceWatch>,
) {
    fun watches(variantId: String, kind: CommerceWatchKind): Boolean = CommerceWatch(variantId, kind) in watches
}

interface CommerceAlertsRepository {
    suspend fun preferences(): AppResult<CommerceAlertPreferences>
    suspend fun campaignConsent(): AppResult<Boolean>
    suspend fun setCampaignConsent(enabled: Boolean): AppResult<Boolean>
    suspend fun setCart(enabled: Boolean): AppResult<CommerceAlertPreferences>
    suspend fun setWatch(variantId: String, kind: CommerceWatchKind, enabled: Boolean): AppResult<CommerceAlertPreferences>
}

sealed interface CommerceAlertDestination {
    data object Cart : CommerceAlertDestination
    data object Catalog : CommerceAlertDestination
    data class Product(val slug: String) : CommerceAlertDestination
    data class Order(val id: String) : CommerceAlertDestination
}

private val storefrontSlug = Regex("[\\p{L}\\p{M}\\p{N}_-]{1,191}")

private val customerOrderKind = setOf("ORDER_CREATED", "ORDER_CANCELLED", "ORDER_EXPIRED", "PAYMENT_VERIFIED",
    "PAYMENT_FAILED", "PAYMENT_REFUNDED", "SHIPMENT_DISPATCHED", "SHIPMENT_DELIVERED", "DOOR_QUOTE_APPROVED")
private val orderIdPattern = Regex("[A-Za-z0-9_-]{1,191}")

/** Only verified in-app destinations; order ownership remains enforced by the order API. */
fun NotificationItem.commerceDestination(): CommerceAlertDestination? {
    val raw = href?.takeIf { it.length in 1..200 && it.startsWith("/") && !it.startsWith("//") } ?: return null
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    if (uri.isAbsolute || uri.rawAuthority != null || uri.rawQuery != null || uri.rawFragment != null) return null
    val path = uri.path ?: return null
    return when (kind) {
        "COMMERCE_CART" -> CommerceAlertDestination.Cart.takeIf { path == "/cart" }
        "COMMERCE_STOCK", "COMMERCE_PRICE" -> when {
            path == "/catalog" -> CommerceAlertDestination.Catalog
            path.startsWith("/products/") -> path.removePrefix("/products/").takeIf(storefrontSlug::matches)
                ?.let { CommerceAlertDestination.Product(it) }
            else -> null
        }
        in customerOrderKind -> if (path.startsWith("/orders/")) {
            path.removePrefix("/orders/").takeIf(orderIdPattern::matches)?.let { CommerceAlertDestination.Order(it) }
        } else null
        else -> null
    }
}
