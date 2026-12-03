package ir.iraniyaragh.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class ApiEnvelope<T>(val data: T, val meta: JsonObject? = null)

@Serializable
data class ApiFailureDto(
    val code: String,
    val message: String,
    val requestId: String,
    val statusCode: Int,
    val details: JsonElement? = null,
)

@Serializable
data class MoneyDto(val amount: String, val currency: String = "IRR")

@Serializable
data class ImageSourceDto(val url: String, val width: Int, val height: Int, val type: String = "")

@Serializable
data class MediaImageDto(
    val id: String,
    val kind: String = "IMAGE",
    val position: Int = 0,
    val role: String? = null,
    val alt: String = "",
    val caption: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val sources: List<ImageSourceDto> = emptyList(),
)

@Serializable
data class ProductListItemDto(
    val id: String,
    val name: String,
    val slug: String,
    val status: String = "PUBLISHED",
    val brandId: String? = null,
    val categoryId: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val primaryMedia: MediaImageDto? = null,
    val startingPrice: MoneyDto? = null,
    val previousPrice: MoneyDto? = null,
    val stockStatus: String? = null,
)

@Serializable
data class PageMetaDto(val page: Int, val perPage: Int, val total: Int, val pages: Int)

@Serializable
data class ProductListDataDto(val items: List<ProductListItemDto>, val meta: PageMetaDto)

@Serializable
data class VariantAttributeDto(
    val attributeCode: String,
    val attributeName: String = "",
    val optionCode: String,
    val optionLabel: String = "",
    val isVariantAxis: Boolean = false,
)

@Serializable
data class DimensionsDto(val lengthCm: Double? = null, val widthCm: Double? = null, val heightCm: Double? = null)

@Serializable
data class ProductVariantDto(
    val id: String,
    val sku: String,
    val title: String? = null,
    val salePrice: MoneyDto,
    val isActive: Boolean = false,
    val status: String? = null,
    val attributeValues: List<VariantAttributeDto> = emptyList(),
    val dimensions: DimensionsDto? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class BrandSummaryDto(
    val id: String,
    val name: String,
    val slug: String,
    val productCount: Int = 0,
    val image: MediaImageDto? = null,
)

@Serializable
data class CategorySummaryDto(
    val id: String,
    val name: String,
    val slug: String,
    val parentId: String? = null,
    val productCount: Int = 0,
    val image: MediaImageDto? = null,
)

@Serializable
data class CategoryNodeDto(
    val id: String,
    val name: String,
    val slug: String,
    val parentId: String? = null,
    val children: List<CategoryNodeDto> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = "",
    val image: MediaImageDto? = null,
)

@Serializable
data class ProductDetailDto(
    val id: String,
    val name: String,
    val slug: String,
    val status: String = "PUBLISHED",
    val brandId: String? = null,
    val categoryId: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val primaryMedia: MediaImageDto? = null,
    val startingPrice: MoneyDto? = null,
    val previousPrice: MoneyDto? = null,
    val stockStatus: String? = null,
    val description: String? = null,
    val brand: BrandSummaryDto? = null,
    val category: CategorySummaryDto? = null,
    val variants: List<ProductVariantDto> = emptyList(),
    val media: List<MediaImageDto> = emptyList(),
)

@Serializable
data class ProductDetailDataDto(val product: ProductDetailDto)

@Serializable
data class PublicAvailabilityItemDto(
    val variantId: String,
    val status: String? = null,
)

@Serializable
data class PublicAvailabilityDataDto(
    val items: List<PublicAvailabilityItemDto> = emptyList(),
)

@Serializable
data class CategoryTreeDataDto(val tree: List<CategoryNodeDto>)

@Serializable
data class BrandListDataDto(val items: List<BrandSummaryDto>)

@Serializable
data class BannerImageDto(val url: String, val width: Int, val height: Int)

@Serializable
data class BannerDto(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val ctaLabel: String = "",
    val href: String = "/",
    val imageAlt: String = "",
    val desktopImage: BannerImageDto,
    val mobileImage: BannerImageDto? = null,
)

@Serializable
data class BannersDataDto(val banners: List<BannerDto>)

@Serializable
data class ShopSectionDto(
    val id: String,
    val kind: String = "manual",
    val title: String = "",
    val description: String = "",
    val enabled: Boolean = true,
    val limit: Int = 8,
    val categoryId: String? = null,
    val productIds: List<String> = emptyList(),
)

@Serializable
data class ShopConfigDto(
    val hero: List<BannerDto> = emptyList(),
    val banners: List<BannerDto> = emptyList(),
    val categoryIds: List<String> = emptyList(),
    val brandIds: List<String> = emptyList(),
    val sections: List<ShopSectionDto> = emptyList(),
)

@Serializable
data class ShopDataDto(val config: ShopConfigDto)

@Serializable
data class CollectionSectionDto(val categoryId: String, val sortBy: String = "NEWEST")

@Serializable
data class CollectionsConfigDto(
    val version: Int = 0,
    val sections: List<CollectionSectionDto> = emptyList(),
    val updatedAt: String? = null,
)

@Serializable
data class CollectionsDataDto(val config: CollectionsConfigDto)

@Serializable
data class FacetDto(val id: String, val name: String, val slug: String, val count: Int)

@Serializable
data class FacetsDto(val categories: List<FacetDto> = emptyList(), val brands: List<FacetDto> = emptyList())

@Serializable
data class SearchDataDto(
    val items: List<ProductListItemDto>,
    val meta: PageMetaDto,
    val facets: FacetsDto = FacetsDto(),
    val correctedQuery: String? = null,
    val degraded: Boolean = false,
)

@Serializable
data class PopularDataDto(val queries: List<String>)

@Serializable
data class CategoryFilterOptionDto(val code: String, val label: String)

@Serializable
data class CategoryFilterAttributeDto(val code: String, val name: String, val options: List<CategoryFilterOptionDto> = emptyList())

@Serializable
data class CategoryFiltersDataDto(val attributes: List<CategoryFilterAttributeDto> = emptyList())

@Serializable
data class StorefrontHelperDataDto(val enabled: Boolean)

@Serializable
data class StorefrontContactDto(val id: String, val channel: String, val label: String, val value: String)

@Serializable
data class StorefrontContactsDataDto(val links: List<StorefrontContactDto> = emptyList())

@Serializable
data class SearchClickRequestDto(val q: String, val productId: String)

@Serializable
data class SearchClickDto(val recorded: Boolean)
