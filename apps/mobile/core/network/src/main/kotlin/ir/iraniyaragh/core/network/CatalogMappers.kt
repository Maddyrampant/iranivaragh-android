package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.model.AttributeFacet
import ir.iraniyaragh.core.model.AttributeOptionFacet
import ir.iraniyaragh.core.model.Banner
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.model.CategoryFilters
import ir.iraniyaragh.core.model.ContactLink
import ir.iraniyaragh.core.model.ImageSource
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.PageMeta
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductImage
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.SearchFacet
import ir.iraniyaragh.core.model.ShopConfig
import ir.iraniyaragh.core.model.ShopSection
import ir.iraniyaragh.core.network.dto.BannerDto
import ir.iraniyaragh.core.network.dto.BrandSummaryDto
import ir.iraniyaragh.core.network.dto.CategoryFilterAttributeDto
import ir.iraniyaragh.core.network.dto.CategoryFiltersDataDto
import ir.iraniyaragh.core.network.dto.CategoryNodeDto
import ir.iraniyaragh.core.network.dto.StorefrontContactDto
import ir.iraniyaragh.core.network.dto.FacetDto
import ir.iraniyaragh.core.network.dto.MediaImageDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.PageMetaDto
import ir.iraniyaragh.core.network.dto.ProductDetailDto
import ir.iraniyaragh.core.network.dto.ProductListItemDto
import ir.iraniyaragh.core.network.dto.ShopConfigDto

fun MoneyDto.toDomain(): Money = Money(amount.toBigInteger(), currency)

fun MediaImageDto.toDomain(): ProductImage = ProductImage(
    id = id,
    alt = alt,
    width = width,
    height = height,
    sources = sources.map { ImageSource(it.url, it.width, it.height, it.type) },
)

internal fun String?.toStockStatus(): StockStatus = when (this) {
    "IN_STOCK" -> StockStatus.IN_STOCK
    "LOW_STOCK" -> StockStatus.LOW_STOCK
    "OUT_OF_STOCK" -> StockStatus.OUT_OF_STOCK
    else -> StockStatus.UNKNOWN
}

fun ProductListItemDto.toDomain(): ProductSummary = ProductSummary(
    id = id,
    name = name,
    slug = slug,
    startingPrice = startingPrice?.toDomain(),
    previousPrice = previousPrice?.toDomain(),
    stockStatus = stockStatus.toStockStatus(),
    image = primaryMedia?.toDomain(),
    brandId = brandId,
    categoryId = categoryId,
)

fun PageMetaDto.toDomain() = PageMeta(page, perPage, total, pages)

fun ProductDetailDto.toDomain(): ProductDetail = ProductDetail(
    product = ProductSummary(
        id = id,
        name = name,
        slug = slug,
        startingPrice = startingPrice?.toDomain(),
        previousPrice = previousPrice?.toDomain(),
         stockStatus = stockStatus.toStockStatus(),
         image = primaryMedia?.toDomain(),
         brandId = brandId,
         categoryId = categoryId,
     ),

    description = description,
    brandName = brand?.name,
    categoryName = category?.name,
    variants = variants.map { variant ->
        ir.iraniyaragh.core.model.ProductVariant(
            id = variant.id,
            sku = variant.sku,
            title = variant.title,
            salePrice = variant.salePrice.toDomain(),
            isActive = variant.isActive,
            stockStatus = StockStatus.UNKNOWN,
            attributeValues = variant.attributeValues.map { attribute ->
                ir.iraniyaragh.core.model.VariantAttribute(
                    attributeCode = attribute.attributeCode,
                    attributeName = attribute.attributeName,
                    optionCode = attribute.optionCode,
                    optionLabel = attribute.optionLabel,
                    isVariantAxis = attribute.isVariantAxis,
                )
            },
            lengthCm = variant.dimensions?.lengthCm,
            widthCm = variant.dimensions?.widthCm,
            heightCm = variant.dimensions?.heightCm,
        )
    },
    media = media.filter { it.kind == "IMAGE" }.map(MediaImageDto::toDomain),
)

fun CategoryNodeDto.toDomain(): Category = Category(
    id = id,
    name = name,
    slug = slug,
    parentId = parentId,
    children = children.map(CategoryNodeDto::toDomain),
    image = image?.toDomain(),
)

fun BrandSummaryDto.toDomain(): Brand = Brand(id, name, slug, image?.toDomain(), productCount)

fun CategoryFiltersDataDto.toDomain(): CategoryFilters = CategoryFilters(
    attributes.map { it.toDomain() },
)

fun CategoryFilterAttributeDto.toDomain(): AttributeFacet = AttributeFacet(
    code = code,
    name = name,
    options = options.map { AttributeOptionFacet(it.code, it.label) },
)

fun StorefrontContactDto.toDomain(): ContactLink = ContactLink(id, channel, label, value)

fun BannerDto.toDomain(): Banner {
    val image = mobileImage?.takeIf { !it.url.isNullOrBlank() } ?: desktopImage
    return Banner(
        id = id,
        title = title,
        subtitle = subtitle,
        ctaLabel = ctaLabel,
        href = href,
        imageAlt = imageAlt,
        imageUrl = image.url,
        imageWidth = image.width,
        imageHeight = image.height,
    )
}

fun ShopConfigDto.toDomain(): ShopConfig = ShopConfig(
    categoryIds = categoryIds,
    brandIds = brandIds,
    hero = hero.map(BannerDto::toDomain),
    banners = banners.map(BannerDto::toDomain),
    sections = sections.map {
        ShopSection(it.id, it.kind, it.title, it.description, it.enabled, it.limit, it.categoryId, it.productIds)
    },
)

fun FacetDto.toDomain(): SearchFacet = SearchFacet(id, name, slug, count)
