package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppDispatchers
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.database.CatalogDao
import ir.iraniyaragh.core.database.CachedProductEntity
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.SearchQuery
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.BannerDto
import ir.iraniyaragh.core.network.dto.BannerImageDto
import ir.iraniyaragh.core.network.dto.BannersDataDto
import ir.iraniyaragh.core.network.dto.BrandListDataDto
import ir.iraniyaragh.core.network.dto.CategoryFiltersDataDto
import ir.iraniyaragh.core.network.dto.CategoryNodeDto
import ir.iraniyaragh.core.network.dto.CategoryTreeDataDto
import ir.iraniyaragh.core.network.dto.CollectionsDataDto
import ir.iraniyaragh.core.network.dto.PageMetaDto
import ir.iraniyaragh.core.network.dto.PopularDataDto
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.ProductDetailDataDto
import ir.iraniyaragh.core.network.dto.ProductDetailDto
import ir.iraniyaragh.core.network.dto.ProductVariantDto
import ir.iraniyaragh.core.network.dto.PublicAvailabilityItemDto
import ir.iraniyaragh.core.network.dto.ProductListDataDto
import ir.iraniyaragh.core.network.dto.PublicAvailabilityDataDto
import ir.iraniyaragh.core.network.dto.SearchClickDto
import ir.iraniyaragh.core.network.dto.SearchClickRequestDto
import ir.iraniyaragh.core.network.dto.SearchDataDto
import ir.iraniyaragh.core.network.dto.ShopDataDto
import ir.iraniyaragh.core.network.dto.StorefrontContactsDataDto
import ir.iraniyaragh.core.network.dto.StorefrontHelperDataDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class CatalogRepositoryContractTest {
    private val api = FakeCatalogApi()
    private val repository = CatalogRepositoryImpl(
        api = api,
        dao = FakeCatalogDao(),
        json = Json,
        dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined),
        appOrigin = "https://iraniyaragh.com",
    )

    @Test
    fun enrichesActiveProductVariantsWithPublicAvailability() = runTest {
        api.productResult = {
            Response.success(
                ApiEnvelope(
                    ProductDetailDataDto(
                        ProductDetailDto(
                            id = "p1",
                            name = "یراق",
                            slug = "yragh",
                            variants = listOf(
                                ProductVariantDto(
                                    id = "v1",
                                    sku = "s1",
                                    salePrice = MoneyDto("1000"),
                                    isActive = true,
                                ),
                                ProductVariantDto(
                                    id = "v2",
                                    sku = "s2",
                                    salePrice = MoneyDto("2000"),
                                    isActive = false,
                                ),
                                ProductVariantDto(
                                    id = "v3",
                                    sku = "s3",
                                    salePrice = MoneyDto("3000"),
                                    isActive = true,
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }
        api.availabilityResult = {
            Response.success(
                PublicAvailabilityDataDto(
                    listOf(
                        PublicAvailabilityItemDto("v1", "OUT_OF_STOCK"),
                        PublicAvailabilityItemDto("v3", "IN_STOCK"),
                    ),
                ),
            )
        }

        val result = repository.product("yragh") as AppResult.Success

        assertEquals("v1,v3", api.availabilityQueries.single())
        assertEquals(StockStatus.IN_STOCK, result.data.product.stockStatus)
        assertEquals(StockStatus.OUT_OF_STOCK, result.data.variants.first { it.id == "v1" }.stockStatus)
        assertEquals(StockStatus.UNKNOWN, result.data.variants.first { it.id == "v2" }.stockStatus)
        assertEquals(StockStatus.IN_STOCK, result.data.variants.first { it.id == "v3" }.stockStatus)
    }

    @Test
    fun keepsProductVisibleWhenAvailabilityFails() = runTest {
        api.productResult = {
            Response.success(
                ApiEnvelope(
                    ProductDetailDataDto(
                        ProductDetailDto(
                            id = "p1",
                            name = "یراق",
                            slug = "yragh",
                            variants = listOf(
                                ProductVariantDto(
                                    id = "v1",
                                    sku = "s1",
                                    salePrice = MoneyDto("1000"),
                                    isActive = true,
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }
        api.availabilityResult = { throw IOException("offline") }

        val result = repository.product("yragh") as AppResult.Success

        assertEquals(StockStatus.UNKNOWN, result.data.product.stockStatus)
        assertEquals(StockStatus.UNKNOWN, result.data.variants.single().stockStatus)
        assertEquals("offline", result.partialFailure?.cause?.message)
    }

    @Test
    fun rejectsInvalidProductQueryBeforeNetwork() = runTest {
        val result = repository.products(ProductQuery(perPage = 0))

        assertTrue(result is AppResult.Failure)
        assertEquals(AppErrorKind.VALIDATION, (result as AppResult.Failure).error.kind)
        assertEquals(0, api.productQueries.size)
    }

    @Test
    fun rejectsInvalidSearchQueryBeforeNetwork() = runTest {
        val result = repository.search(SearchQuery(q = "x"))

        assertTrue(result is AppResult.Failure)
        assertEquals(AppErrorKind.VALIDATION, (result as AppResult.Failure).error.kind)
        assertEquals(0, api.searchQueries.size)
    }

    @Test
    fun rejectsInvalidPriceRangeBeforeNetwork() = runTest {
        val result = repository.products(ProductQuery(minPrice = "200", maxPrice = "100"))

        assertTrue(result is AppResult.Failure)
        assertEquals(AppErrorKind.VALIDATION, (result as AppResult.Failure).error.kind)
        assertEquals(0, api.productQueries.size)
    }

    @Test
    fun buildsExactProductQueryParams() = runTest {
        val result = repository.products(
            ProductQuery(
                page = 2,
                perPage = 12,
                search = "یراق",
                categoryId = "c1",
                brandId = "b1",
                sortBy = "price",
                sortDir = "asc",
                minPrice = "1000",
                maxPrice = "200000",
                available = true,
                discounted = false,
                ids = listOf("p1", "p2"),
                slugs = listOf("one", "two"),
                attributes = mapOf("color" to "silver", "material" to "brass"),
            ),
        )

        assertTrue(result is AppResult.Success)
        assertEquals(
            mapOf(
                "page" to "2",
                "perPage" to "12",
                "search" to "یراق",
                "categoryId" to "c1",
                "brandId" to "b1",
                "sortBy" to "price",
                "sortDir" to "asc",
                "minPrice" to "1000",
                "maxPrice" to "200000",
                "available" to "true",
                "discounted" to "false",
                "ids" to "p1,p2",
                "slugs" to "one,two",
                "attributes" to "{\"color\":\"silver\",\"material\":\"brass\"}",
            ),
            api.productQueries.single(),
        )
    }

    @Test
    fun buildsExactSearchQueryParams() = runTest {
        val result = repository.search(
            SearchQuery(
                q = "دستگیره",
                page = 3,
                perPage = 18,
                categoryId = "c1",
                brandId = "b1",
                sortBy = "popular",
                sortDir = "desc",
                minPrice = "1000",
                maxPrice = "200000",
                available = true,
                discounted = false,
                ids = listOf("p1"),
                slugs = listOf("one"),
                attributes = mapOf("color" to "silver"),
            ),
        )

        assertTrue(result is AppResult.Success)
        assertEquals(
            mapOf(
                "q" to "دستگیره",
                "page" to "3",
                "perPage" to "18",
                "sortBy" to "popular",
                "categoryId" to "c1",
                "brandId" to "b1",
                "sortDir" to "desc",
                "minPrice" to "1000",
                "maxPrice" to "200000",
                "available" to "true",
                "discounted" to "false",
                "ids" to "p1",
                "slugs" to "one",
                "attributes" to "{\"color\":\"silver\"}",
            ),
            api.searchQueries.single(),
        )
    }

    @Test
    fun validatesSearchClickInput() = runTest {
        val invalid = repository.recordSearchClick(q = "x", productId = "p1")
        assertTrue(invalid is AppResult.Failure)

        val valid = repository.recordSearchClick(q = "یراق", productId = "p1")
        assertEquals(AppResult.Success(true), valid)
        assertEquals(SearchClickRequestDto("یراق", "p1"), api.clicks.single())
    }

    @Test
    fun homeKeepsSuccessfulSectionsWhenOneCallFails() = runTest {
        configureHomeResponses()
        api.homeHeroResult = { throw IOException("offline") }

        val result = repository.home()

        assertTrue(result is AppResult.Success)
        val success = result as AppResult.Success
        assertEquals(AppErrorKind.OFFLINE, success.partialFailure?.kind)
        assertEquals("cat-1", success.data.categories.single().id)
        assertEquals(2, api.productQueries.size)
    }

    @Test
    fun homeResolvesRelativeBannerUrls() = runTest {
        configureHomeResponses()
        api.homeBannersResult = {
            Response.success(
                ApiEnvelope(
                    BannersDataDto(
                        listOf(
                            BannerDto(
                                id = "banner-1",
                                title = "تیتر",
                                desktopImage = BannerImageDto("/images/banners/home.webp", 1200, 400),
                            ),
                        ),
                    ),
                ),
            )
        }

        val result = repository.home()

        assertTrue(result is AppResult.Success)
        assertEquals(
            "https://iraniyaragh.com/images/banners/home.webp",
            (result as AppResult.Success).data.banners.single().imageUrl,
        )
    }

    @Test
    fun shopKeepsCategoriesWhenConfigFails() = runTest {
        api.shopConfigResult = { throw IOException("offline") }
        api.categoryTreeResult = {
            Response.success(ApiEnvelope(CategoryTreeDataDto(listOf(CategoryNodeDto("cat-1", "لولا", "lola")))))
        }
        api.brandsResult = { Response.success(ApiEnvelope(BrandListDataDto(emptyList()))) }

        val result = repository.shop()

        assertTrue(result is AppResult.Success)
        val success = result as AppResult.Success
        assertEquals(AppErrorKind.OFFLINE, success.partialFailure?.kind)
        assertEquals("لولا", success.data.categories.single().name)
    }

    private fun configureHomeResponses() {
        api.homeHeroResult = { Response.success(ApiEnvelope(BannersDataDto(emptyList()))) }
        api.homeBannersResult = { Response.success(ApiEnvelope(BannersDataDto(emptyList()))) }
        api.categoryTreeResult = {
            Response.success(ApiEnvelope(CategoryTreeDataDto(listOf(CategoryNodeDto("cat-1", "لولا", "lola")))))
        }
        api.brandsResult = { Response.success(ApiEnvelope(BrandListDataDto(emptyList()))) }
    }

    private class FakeCatalogApi : CatalogApi {
        val productQueries = mutableListOf<Map<String, String>>()
        val searchQueries = mutableListOf<Map<String, String>>()
        val clicks = mutableListOf<SearchClickRequestDto>()
        var homeHeroResult: suspend () -> Response<ApiEnvelope<BannersDataDto>> = { unexpected() }
        var homeBannersResult: suspend () -> Response<ApiEnvelope<BannersDataDto>> = { unexpected() }
        var categoryTreeResult: suspend () -> Response<ApiEnvelope<CategoryTreeDataDto>> = { unexpected() }
        var brandsResult: suspend () -> Response<ApiEnvelope<BrandListDataDto>> = { unexpected() }
        var shopConfigResult: suspend () -> Response<ApiEnvelope<ShopDataDto>> = { unexpected() }
        var productResult: suspend () -> Response<ApiEnvelope<ProductDetailDataDto>> = { unexpected() }
        var availabilityResult: suspend () -> Response<PublicAvailabilityDataDto> = { unexpected() }
        val availabilityQueries = mutableListOf<String>()

        override suspend fun products(query: Map<String, String>): Response<ApiEnvelope<ProductListDataDto>> {
            productQueries += query
            return Response.success(
                ApiEnvelope(
                    ProductListDataDto(emptyList(), PageMetaDto(1, 24, 0, 0)),
                ),
            )
        }

        override suspend fun search(query: Map<String, String>): Response<ApiEnvelope<SearchDataDto>> {
            searchQueries += query
            return Response.success(
                ApiEnvelope(
                    SearchDataDto(emptyList(), PageMetaDto(1, 24, 0, 0)),
                ),
            )
        }

        override suspend fun recordClick(input: SearchClickRequestDto): Response<ApiEnvelope<SearchClickDto>> {
            clicks += input
            return Response.success(ApiEnvelope(SearchClickDto(true)))
        }

        override suspend fun product(idOrSlug: String): Response<ApiEnvelope<ProductDetailDataDto>> = productResult()

        override suspend fun availability(variantIds: String): Response<PublicAvailabilityDataDto> {
            availabilityQueries += variantIds
            return availabilityResult()
        }

        override suspend fun categoryTree(): Response<ApiEnvelope<CategoryTreeDataDto>> = categoryTreeResult()

        override suspend fun categoryFilters(id: String): Response<ApiEnvelope<CategoryFiltersDataDto>> = unexpected()

        override suspend fun brands(): Response<ApiEnvelope<BrandListDataDto>> = brandsResult()

        override suspend fun shopConfig(): Response<ApiEnvelope<ShopDataDto>> = shopConfigResult()

        override suspend fun homeHero(): Response<ApiEnvelope<BannersDataDto>> = homeHeroResult()

        override suspend fun homeBanners(): Response<ApiEnvelope<BannersDataDto>> = homeBannersResult()

        override suspend fun homeCollections(): Response<ApiEnvelope<CollectionsDataDto>> = unexpected()

        override suspend fun storefrontHelper(): Response<ApiEnvelope<StorefrontHelperDataDto>> = unexpected()

        override suspend fun storefrontContacts(): Response<ApiEnvelope<StorefrontContactsDataDto>> = unexpected()

        override suspend fun suggest(query: Map<String, String>): Response<ApiEnvelope<SearchDataDto>> = unexpected()

        override suspend fun popular(): Response<ApiEnvelope<PopularDataDto>> = unexpected()

        private fun unexpected(): Nothing = error("Unexpected API call")
    }

    private class FakeCatalogDao : CatalogDao {
        override suspend fun cachedProducts(limit: Int): List<CachedProductEntity> = emptyList()

        override suspend fun cachedProduct(idOrSlug: String): CachedProductEntity? = null

        override suspend fun upsert(products: List<CachedProductEntity>) = Unit

        override suspend fun evictBefore(before: Long) = Unit
    }
}
