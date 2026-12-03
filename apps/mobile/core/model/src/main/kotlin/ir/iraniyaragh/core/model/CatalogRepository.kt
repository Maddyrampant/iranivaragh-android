package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

data class ProductQuery(
    val page: Int = 1,
    val perPage: Int = 24,
    val search: String? = null,
    val categoryId: String? = null,
    val brandId: String? = null,
    val sortBy: String? = null,
    val sortDir: String? = null,
    val minPrice: String? = null,
    val maxPrice: String? = null,
    val available: Boolean? = null,
    val discounted: Boolean? = null,
    val ids: List<String>? = null,
    val slugs: List<String>? = null,
    val attributes: Map<String, String> = emptyMap(),
)

data class SearchQuery(
    val q: String,
    val page: Int = 1,
    val perPage: Int = 24,
    val categoryId: String? = null,
    val brandId: String? = null,
    val sortBy: String = "relevance",
    val sortDir: String? = null,
    val minPrice: String? = null,
    val maxPrice: String? = null,
    val available: Boolean? = null,
    val discounted: Boolean? = null,
    val ids: List<String>? = null,
    val slugs: List<String>? = null,
    val attributes: Map<String, String> = emptyMap(),
)

interface CatalogRepository {
    suspend fun home(): AppResult<HomeContent>
    suspend fun shop(): AppResult<ShopContent>
    suspend fun categories(): AppResult<List<Category>>
    suspend fun brands(): AppResult<List<Brand>>
    suspend fun products(query: ProductQuery): AppResult<CatalogPage>
    suspend fun product(idOrSlug: String): AppResult<ProductDetail>
    suspend fun categoryFilters(categoryId: String): AppResult<CategoryFilters>
    suspend fun search(query: SearchQuery): AppResult<SearchResult>
    suspend fun suggest(query: SearchQuery): AppResult<SearchResult>
    suspend fun popularSearches(): AppResult<List<String>>
    suspend fun recordSearchClick(q: String, productId: String): AppResult<Boolean>
    suspend fun storefrontSupport(): AppResult<StorefrontSupport>
}
