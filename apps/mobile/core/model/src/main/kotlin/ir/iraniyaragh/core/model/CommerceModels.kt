package ir.iraniyaragh.core.model

import java.math.BigInteger

data class Money(val amount: BigInteger, val currency: String = "IRR")

enum class StockStatus { IN_STOCK, LOW_STOCK, OUT_OF_STOCK, UNKNOWN }

data class ImageSource(val url: String, val width: Int, val height: Int, val type: String)

data class ProductImage(
    val id: String,
    val alt: String,
    val width: Int,
    val height: Int,
    val sources: List<ImageSource>,
)

data class VariantAttribute(
    val attributeCode: String,
    val attributeName: String,
    val optionCode: String,
    val optionLabel: String,
    val isVariantAxis: Boolean,
)

data class ProductVariant(
    val id: String,
    val sku: String,
    val title: String?,
    val salePrice: Money,
    val isActive: Boolean,
    val stockStatus: StockStatus,
    val attributeValues: List<VariantAttribute>,
    val lengthCm: Double?,
    val widthCm: Double?,
    val heightCm: Double?,
)

data class ProductSummary(
    val id: String,
    val name: String,
    val slug: String,
    val startingPrice: Money?,
    val previousPrice: Money?,
    val stockStatus: StockStatus,
    val image: ProductImage?,
    val brandId: String? = null,
    val categoryId: String? = null,
)

data class ProductDetail(
    val product: ProductSummary,
    val description: String?,
    val brandName: String?,
    val categoryName: String?,
    val variants: List<ProductVariant>,
    val media: List<ProductImage>,
)

data class Category(
    val id: String,
    val name: String,
    val slug: String,
    val parentId: String?,
    val children: List<Category>,
    val image: ProductImage?,
    val productCount: Int = 0,
)

data class Brand(
    val id: String,
    val name: String,
    val slug: String,
    val image: ProductImage?,
    val productCount: Int = 0,
)

data class PageMeta(val page: Int, val perPage: Int, val total: Int, val pages: Int)

data class CatalogPage(val items: List<ProductSummary>, val meta: PageMeta)

data class Banner(
    val id: String,
    val title: String,
    val subtitle: String?,
    val ctaLabel: String,
    val href: String,
    val imageAlt: String,
    val imageUrl: String,
    val imageWidth: Int,
    val imageHeight: Int,
)

data class ShopConfig(
    val categoryIds: List<String>,
    val brandIds: List<String>,
    val hero: List<Banner>,
    val banners: List<Banner>,
    val sections: List<ShopSection>,
)

data class ShopSection(
    val id: String,
    val kind: String,
    val title: String,
    val description: String,
    val enabled: Boolean,
    val limit: Int,
    val categoryId: String?,
    val productIds: List<String>,
)

data class ShopSectionContent(val section: ShopSection, val products: List<ProductSummary>)

data class ShopContent(
    val config: ShopConfig,
    val categories: List<Category>,
    val brands: List<Brand>,
    val sections: List<ShopSectionContent>,
)

data class AttributeOptionFacet(val code: String, val label: String)

data class AttributeFacet(val code: String, val name: String, val options: List<AttributeOptionFacet>)

data class CategoryFilters(val attributes: List<AttributeFacet>)

data class ContactLink(val id: String, val channel: String, val label: String, val value: String)

data class StorefrontSupport(val helperEnabled: Boolean, val contacts: List<ContactLink>)

data class SearchFacet(val id: String, val name: String, val slug: String, val count: Int)

data class SearchResult(
    val page: CatalogPage,
    val facets: List<SearchFacet>,
    val facetGroups: Map<String, List<SearchFacet>>,
    val correctedQuery: String?,
    val degraded: Boolean,
)

data class HomeContent(
    val hero: List<Banner>,
    val banners: List<Banner>,
    val categories: List<Category>,
    val brands: List<Brand>,
    val featuredProducts: List<ProductSummary>,
    val newArrivals: List<ProductSummary>,
)
