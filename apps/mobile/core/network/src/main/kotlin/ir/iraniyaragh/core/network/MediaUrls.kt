package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.Banner
import ir.iraniyaragh.core.model.BlogImage
import ir.iraniyaragh.core.model.BlogPage
import ir.iraniyaragh.core.model.BlogPost
import ir.iraniyaragh.core.model.BlogPostSummary
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductImage
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.ShopConfig

internal object MediaUrls {
    fun resolve(origin: String, raw: String?): String? {
        val value = raw?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
        if (value.startsWith("https://", ignoreCase = true)) return value
        if (value.startsWith("http://", ignoreCase = true)) {
            return value.replaceFirst("http://", "https://", ignoreCase = true)
        }
        if (origin.isBlank()) return value
        val base = origin.trimEnd('/')
        val scheme = when {
            base.startsWith("https://", ignoreCase = true) -> "https"
            base.startsWith("http://", ignoreCase = true) -> "http"
            else -> "https"
        }
        return when {
            value.startsWith("//") -> "$scheme:$value"
            value.startsWith("/") -> "$base$value"
            else -> "$base/$value"
        }
    }
}

internal fun Banner.withOrigin(origin: String): Banner = copy(
    imageUrl = MediaUrls.resolve(origin, imageUrl) ?: imageUrl,
)

internal fun ProductImage.withOrigin(origin: String): ProductImage = copy(
    sources = sources.map { source -> source.copy(url = MediaUrls.resolve(origin, source.url) ?: source.url) },
)

internal fun ProductSummary.withOrigin(origin: String): ProductSummary = copy(
    image = image?.withOrigin(origin),
)

internal fun ProductDetail.withOrigin(origin: String): ProductDetail = copy(
    product = product.withOrigin(origin),
    media = media.map { it.withOrigin(origin) },
)

internal fun Category.withOrigin(origin: String): Category = copy(
    image = image?.withOrigin(origin),
    children = children.map { it.withOrigin(origin) },
)

internal fun Brand.withOrigin(origin: String): Brand = copy(
    image = image?.withOrigin(origin),
)

internal fun ShopConfig.withOrigin(origin: String): ShopConfig = copy(
    hero = hero.map { it.withOrigin(origin) },
    banners = banners.map { it.withOrigin(origin) },
)

internal fun BlogImage.withOrigin(origin: String): BlogImage = copy(
    url = MediaUrls.resolve(origin, url) ?: url,
)

internal fun BlogPostSummary.withOrigin(origin: String): BlogPostSummary = copy(
    cover = cover?.withOrigin(origin),
)

internal fun BlogPage.withOrigin(origin: String): BlogPage = copy(
    items = items.map { it.withOrigin(origin) },
)

internal fun BlogPost.withOrigin(origin: String): BlogPost = copy(
    post = post.withOrigin(origin),
)
