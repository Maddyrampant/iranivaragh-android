package ir.iraniyaragh.core.testing

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.CatalogPage
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.model.CategoryFilters
import ir.iraniyaragh.core.model.HomeContent
import ir.iraniyaragh.core.model.PageMeta
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.SearchQuery
import ir.iraniyaragh.core.model.SearchResult
import ir.iraniyaragh.core.model.ShopContent
import ir.iraniyaragh.core.model.StorefrontSupport

class FakeCatalogRepository : CatalogRepository {
    var homeResult: AppResult<HomeContent> = AppResult.Success(
        HomeContent(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    )
    var shopResult: AppResult<ShopContent>? = null
    var categoriesResult: AppResult<List<Category>> = AppResult.Success(emptyList())
    var brandsResult: AppResult<List<Brand>> = AppResult.Success(emptyList())
    var productsResult: AppResult<CatalogPage> = AppResult.Success(CatalogPage(emptyList(), PageMeta(1, 24, 0, 0)))
    var productResult: AppResult<ProductDetail>? = null
    var categoryFiltersResult: AppResult<CategoryFilters> = AppResult.Success(CategoryFilters(emptyList()))
    var searchResult: AppResult<SearchResult>? = null
    var suggestResult: AppResult<SearchResult>? = null
    var popularResult: AppResult<List<String>> = AppResult.Success(emptyList())
    var supportResult: AppResult<StorefrontSupport> = AppResult.Success(StorefrontSupport(false, emptyList()))
    var lastQuery: ProductQuery? = null
    var lastSearchQuery: SearchQuery? = null
    var lastClick: Pair<String, String>? = null

    override suspend fun home(): AppResult<HomeContent> = homeResult

    override suspend fun shop(): AppResult<ShopContent> =
        shopResult ?: AppResult.Success(ShopContent(
            ir.iraniyaragh.core.model.ShopConfig(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            emptyList(),
            emptyList(),
            emptyList(),
        ))

    override suspend fun categories(): AppResult<List<Category>> = categoriesResult

    override suspend fun brands(): AppResult<List<Brand>> = brandsResult

    override suspend fun products(query: ProductQuery): AppResult<CatalogPage> {
        lastQuery = query
        return productsResult
    }

    override suspend fun product(idOrSlug: String): AppResult<ProductDetail> =
        productResult ?: error("productResult not configured")

    override suspend fun categoryFilters(categoryId: String): AppResult<CategoryFilters> = categoryFiltersResult

    override suspend fun search(query: SearchQuery): AppResult<SearchResult> {
        lastSearchQuery = query
        return searchResult ?: error("searchResult not configured")
    }

    override suspend fun suggest(query: SearchQuery): AppResult<SearchResult> {
        lastSearchQuery = query
        return suggestResult ?: search(query)
    }

    override suspend fun popularSearches(): AppResult<List<String>> = popularResult

    override suspend fun recordSearchClick(q: String, productId: String): AppResult<Boolean> {
        lastClick = q to productId
        return AppResult.Success(true)
    }

    override suspend fun storefrontSupport(): AppResult<StorefrontSupport> = supportResult
}
