package ir.iraniyaragh.core.model

import androidx.paging.PagingSource
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPagingSourcesTest {
    private val product = ProductSummary(
        id = "p1",
        name = "یراق",
        slug = "yragh",
        startingPrice = null,
        previousPrice = null,
        stockStatus = StockStatus.IN_STOCK,
        image = null,
    )

    @Test
    fun productPagingSourceLoadsPageAndBuildsKeys() = runTest {
        val repository = FakeCatalogRepository(
            productsResult = AppResult.Success(
                CatalogPage(listOf(product), PageMeta(page = 2, perPage = 100, total = 200, pages = 2)),
            ),
        )
        val source = ProductPagingSource(repository, ProductQuery())

        val result = source.load(PagingSource.LoadParams.Refresh(key = 2, loadSize = 200, placeholdersEnabled = false))

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(listOf(product), page.data)
        assertEquals(1, page.prevKey)
        assertEquals(null, page.nextKey)
        assertEquals(2, repository.productQueries.single().page)
        assertEquals(100, repository.productQueries.single().perPage)
    }

    @Test
    fun productPagingSourceMapsFailures() = runTest {
        val repository = FakeCatalogRepository(
            productsResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE)),
        )
        val source = ProductPagingSource(repository, ProductQuery())

        val result = source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))

        assertTrue(result is PagingSource.LoadResult.Error)
    }

    @Test
    fun searchPagingSourceSkipsInvalidQueryBeforeRepository() = runTest {
        val repository = FakeCatalogRepository()
        val source = SearchPagingSource(repository, SearchQuery(q = "x"))

        val result = source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))

        assertTrue(result is PagingSource.LoadResult.Page)
        assertTrue((result as PagingSource.LoadResult.Page).data.isEmpty())
        assertEquals(0, repository.searchQueries.size)
    }

    @Test
    fun searchPagingSourceCoercesLoadSizeToContractMaximum() = runTest {
        val repository = FakeCatalogRepository(
            searchResult = AppResult.Success(
                SearchResult(
                    page = CatalogPage(listOf(product), PageMeta(page = 1, perPage = 24, total = 1, pages = 1)),
                    facets = emptyList(),
                    facetGroups = emptyMap(),
                    correctedQuery = null,
                    degraded = false,
                ),
            ),
        )
        val source = SearchPagingSource(repository, SearchQuery(q = "یراق"))

        val result = source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 200, placeholdersEnabled = false))

        assertTrue(result is PagingSource.LoadResult.Page)
        assertEquals(24, repository.searchQueries.single().perPage)
    }

    private class FakeCatalogRepository(
        private val productsResult: AppResult<CatalogPage> = AppResult.Success(
            CatalogPage(emptyList(), PageMeta(page = 1, perPage = 24, total = 0, pages = 0)),
        ),
        private val searchResult: AppResult<SearchResult> = AppResult.Success(
            SearchResult(
                page = CatalogPage(emptyList(), PageMeta(page = 1, perPage = 24, total = 0, pages = 0)),
                facets = emptyList(),
                facetGroups = emptyMap(),
                correctedQuery = null,
                degraded = false,
            ),
        ),
    ) : CatalogRepository {
        val productQueries = mutableListOf<ProductQuery>()
        val searchQueries = mutableListOf<SearchQuery>()

        override suspend fun home(): AppResult<HomeContent> = unexpected()

        override suspend fun shop(): AppResult<ShopContent> = unexpected()

        override suspend fun categories(): AppResult<List<Category>> = unexpected()

        override suspend fun brands(): AppResult<List<Brand>> = unexpected()

        override suspend fun products(query: ProductQuery): AppResult<CatalogPage> {
            productQueries += query
            return productsResult
        }

        override suspend fun product(idOrSlug: String): AppResult<ProductDetail> = unexpected()

        override suspend fun categoryFilters(categoryId: String): AppResult<CategoryFilters> = unexpected()

        override suspend fun search(query: SearchQuery): AppResult<SearchResult> {
            searchQueries += query
            return searchResult
        }

        override suspend fun suggest(query: SearchQuery): AppResult<SearchResult> = unexpected()

        override suspend fun popularSearches(): AppResult<List<String>> = unexpected()

        override suspend fun recordSearchClick(q: String, productId: String): AppResult<Boolean> = unexpected()

        override suspend fun storefrontSupport(): AppResult<StorefrontSupport> = unexpected()

        private fun unexpected(): Nothing = error("Unexpected repository call")
    }
}
