package com.agon.app.data.remote

import android.text.Html
import com.agon.app.data.Brand
import com.agon.app.data.Category
import com.agon.app.data.Product
import com.agon.app.data.ProductVariant
import com.agon.app.data.StockStatus
import com.agon.app.data.TechnicalSpec
import java.util.Locale
import kotlin.math.abs

internal fun MoneyDto?.toToman(): Long? {
    val raw = this?.amount?.toLongOrNull() ?: return null
    return raw / 10L
}

internal fun String?.toStockStatus(): StockStatus = when (this) {
    "IN_STOCK" -> StockStatus.IN_STOCK
    "LOW_STOCK" -> StockStatus.LOW_STOCK
    "OUT_OF_STOCK" -> StockStatus.OUT_OF_STOCK
    else -> StockStatus.UNKNOWN
}

internal fun MediaDto?.bestUrl(targetWidth: Int = 768): String? {
    val sources = this?.sources.orEmpty().filter { !it.url.isNullOrBlank() }
    if (sources.isEmpty()) return null
    val sized = sources.filter { it.width > 0 }
    return (sized.minByOrNull { abs(it.width - targetWidth) } ?: sources.first()).url
}

internal fun CategoryDto.toCategory(): Category {
    val children = children.map { it.toCategory() }
    return Category(
        id = id,
        nameFa = name,
        subtitleFa = seoDescription ?: seoIntro ?: "",
        imageRes = 0,
        subcategories = children.map { it.nameFa },
        productCount = productCount,
        imageUrl = image.bestUrl(480),
    )
}

internal fun BrandDto.toBrand(): Brand = Brand(
    id = id,
    nameFa = name,
    nameEn = name,
    originFa = "",
)

internal fun ProductListItemDto.toProduct(
    category: Category?,
    brand: Brand?,
): Product {
    val status = stockStatus.toStockStatus()
    val price = startingPrice.toToman() ?: 0L
    val previous = previousPrice.toToman()
    val available = status.isSellable
    val variantId = "${id}_default"
    val fallbackVariant = ProductVariant(
        id = variantId,
        labelFa = "استاندارد",
        colorNameFa = "",
        colorHex = 0xFF9CA3AF,
        sizeSpec = "",
        priceToman = price,
        previousPriceToman = previous,
        stockQty = when (status) {
            StockStatus.IN_STOCK -> 99
            StockStatus.LOW_STOCK -> 1
            else -> 0
        },
        isAvailable = available,
    )
    val title = name.ifBlank { slug }
    return Product(
        id = id,
        sku = "",
        titleFa = title,
        brandId = brand?.id ?: brandId.orEmpty(),
        brandFa = brand?.nameFa ?: "",
        categoryId = category?.id ?: categoryId.orEmpty(),
        categoryFa = category?.nameFa ?: "",
        subcategoryFa = "",
        images = emptyList(),
        variants = listOf(fallbackVariant),
        rating = 0f,
        reviewCount = 0,
        shortSpecFa = listOfNotNull(
            brand?.nameFa?.takeIf { it.isNotBlank() },
            category?.nameFa?.takeIf { it.isNotBlank() },
        ).joinToString(" • "),
        descriptionFa = "",
        installationGuideFa = "",
        warrantyFa = null,
        technicalSpecs = emptyList(),
        attributes = listOfNotNull(
            brand?.nameFa?.takeIf { it.isNotBlank() },
            category?.nameFa?.takeIf { it.isNotBlank() },
        ),
        isFeatured = false,
        isNewArrival = false,
        isSpecialOffer = previous != null && previous > price,
        isCachedOffline = false,
        imageUrls = listOfNotNull(primaryMedia.bestUrl(480)),
        stockStatus = status,
        priceAvailable = startingPrice != null,
        createdAt = createdAt,
    )
}

internal fun ProductDetailDto.toProduct(
    category: Category?,
    brand: Brand?,
    availability: Map<String, String>,
): Product {
    val fallbackStatus = stockStatus.toStockStatus()
    val availabilityKnown = availability.isNotEmpty()
    val mediaUrls = media
        .sortedBy { it.position }
        .mapNotNull { it.bestUrl(768) }
        .distinct()
        .ifEmpty { listOfNotNull(primaryMedia.bestUrl(768)) }
    val price = startingPrice.toToman()
    val previous = previousPrice.toToman()
    val categoryName = category?.nameFa ?: this.category?.name ?: ""
    val brandName = brand?.nameFa ?: this.brand?.name ?: ""

    val mappedVariants = if (variants.isEmpty()) {
        val qty = if (fallbackStatus.isSellable) 99 else 0
        listOf(
            ProductVariant(
                id = "${id}_default",
                labelFa = "استاندارد",
                colorNameFa = "",
                colorHex = 0xFF9CA3AF,
                sizeSpec = "",
                priceToman = price ?: 0L,
                previousPriceToman = previous,
                stockQty = qty,
                isAvailable = qty > 0,
            ),
        )
    } else {
        variants.filter { it.isActive }.map { variant ->
            variant.toVariant(availability, fallbackStatus, price, previous)
        }.ifEmpty {
            variants.map { variant ->
                variant.toVariant(availability, fallbackStatus, price, previous)
            }
        }
    }

    val status = when {
        !availabilityKnown -> fallbackStatus
        mappedVariants.any { it.stockQty > 1 } -> StockStatus.IN_STOCK
        mappedVariants.any { it.isAvailable } -> StockStatus.LOW_STOCK
        mappedVariants.isNotEmpty() -> StockStatus.OUT_OF_STOCK
        else -> fallbackStatus
    }

    val specs = mutableListOf<TechnicalSpec>()
    val seenSpecs = mutableSetOf<String>()
    variants.flatMap { it.attributeValues + it.attributes }.forEach { attr ->
        val key = (attr.attributeNameFa ?: attr.attributeName)?.trim().orEmpty()
        val value = (attr.optionLabelFa ?: attr.optionLabel)?.trim().orEmpty()
        if (key.isNotBlank() && value.isNotBlank() && attr.isVariantAxis && seenSpecs.add("$key:$value")) {
            specs += TechnicalSpec(key, value)
        }
    }

    val attributes = (mappedVariants.flatMap { variant ->
        listOf(variant.colorNameFa, variant.sizeSpec)
    } + listOf(brandName, categoryName))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    return Product(
        id = id,
        sku = variants.firstOrNull()?.sku.orEmpty(),
        titleFa = name.ifBlank { slug },
        brandId = brand?.id ?: brandId.orEmpty(),
        brandFa = brandName,
        categoryId = category?.id ?: categoryId.orEmpty(),
        categoryFa = categoryName,
        subcategoryFa = "",
        images = emptyList(),
        variants = mappedVariants,
        rating = 0f,
        reviewCount = 0,
        shortSpecFa = listOfNotNull(
            brandName.takeIf { it.isNotBlank() },
            categoryName.takeIf { it.isNotBlank() },
        ).joinToString(" • "),
        descriptionFa = htmlToPlainText(description),
        installationGuideFa = "",
        warrantyFa = null,
        technicalSpecs = specs,
        attributes = attributes,
        isFeatured = false,
        isNewArrival = false,
        isSpecialOffer = previous != null && price != null && previous > price,
        isCachedOffline = false,
        relatedProductIds = emptyList(),
        imageUrls = mediaUrls,
        stockStatus = status,
        priceAvailable = price != null,
        createdAt = createdAt,
    )
}

private fun VariantDto.toVariant(
    availability: Map<String, String>,
    fallbackStatus: StockStatus,
    fallbackPrice: Long?,
    fallbackPrevious: Long?,
): ProductVariant {
    val variantStatus = availability[id].toStockStatus()
    val effectiveStatus = when {
        availability.containsKey(id) -> variantStatus
        availability.isEmpty() && fallbackStatus.isSellable -> fallbackStatus
        else -> StockStatus.UNKNOWN
    }
    val qty = when (effectiveStatus) {
        StockStatus.IN_STOCK -> 99
        StockStatus.LOW_STOCK -> 1
        else -> 0
    }
    val labels = attributeValues.mapNotNull { attr ->
        (attr.optionLabelFa ?: attr.optionLabel)?.trim()?.takeIf { it.isNotBlank() }
    }
    val color = attributeValues.firstOrNull { attr ->
        val name = (attr.attributeNameFa ?: attr.attributeName).orEmpty().lowercase(Locale.ROOT)
        name.contains("رنگ") || name.contains("color")
    }?.let { attr -> attr.optionLabelFa ?: attr.optionLabel }.orEmpty()
    val label = title?.takeIf { it.isNotBlank() } ?: labels.joinToString(" • ").ifBlank { sku.orEmpty() }
    val priceValue = (salePrice ?: price).toToman() ?: fallbackPrice ?: 0L

    return ProductVariant(
        id = id,
        labelFa = label,
        colorNameFa = color,
        colorHex = 0xFF9CA3AF,
        sizeSpec = labels.filterNot { it == color }.joinToString(" • "),
        priceToman = priceValue,
        previousPriceToman = fallbackPrevious,
        stockQty = qty,
        isAvailable = qty > 0,
    )
}

internal fun htmlToPlainText(html: String?): String {
    if (html.isNullOrBlank()) return ""
    val text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString()
    return text
        .replace('\u00A0', ' ')
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n\\s*\\n\\s*\\n+"), "\n\n")
        .trim()
}
