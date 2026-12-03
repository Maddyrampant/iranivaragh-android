package ir.iraniyaragh.core.database

import ir.iraniyaragh.core.model.ImageSource
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductImage
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.StockStatus

private fun String.toMoneyOrNull(): Money? = toBigIntegerOrNull()?.let { Money(it) }

fun CachedProductEntity.toDomain(): ProductSummary = ProductSummary(
    id = id,
    name = name,
    slug = slug,
    startingPrice = startingPriceAmount?.toMoneyOrNull(),
    previousPrice = previousPriceAmount?.toMoneyOrNull(),
    stockStatus = runCatching { StockStatus.valueOf(stockStatus) }.getOrDefault(StockStatus.UNKNOWN),
    image = if (imageId != null && imageUrl != null) {
        ProductImage(
            id = imageId,
            alt = imageAlt.orEmpty(),
            width = imageWidth,
            height = imageHeight,
            sources = listOf(ImageSource(imageUrl, imageWidth, imageHeight, "image/webp")),
        )
    } else null,
    brandId = brandId,
    categoryId = categoryId,
)

fun ProductSummary.toEntity(cachedAt: Long): CachedProductEntity = CachedProductEntity(
    id = id,
    name = name,
    slug = slug,
    startingPriceAmount = startingPrice?.amount?.toString(),
    previousPriceAmount = previousPrice?.amount?.toString(),
    stockStatus = stockStatus.name,
    imageId = image?.id,
    imageAlt = image?.alt,
    imageUrl = image?.sources?.firstNotNullOfOrNull { it.url.takeIf { url -> url.isNotBlank() } },
    imageWidth = image?.width ?: 0,
    imageHeight = image?.height ?: 0,
    brandId = brandId,
    categoryId = categoryId,
    cachedAt = cachedAt,
)
