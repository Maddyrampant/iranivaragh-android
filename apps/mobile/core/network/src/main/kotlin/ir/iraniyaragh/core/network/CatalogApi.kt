package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.BannersDataDto
import ir.iraniyaragh.core.network.dto.BrandListDataDto
import ir.iraniyaragh.core.network.dto.CategoryFiltersDataDto
import ir.iraniyaragh.core.network.dto.CategoryTreeDataDto
import ir.iraniyaragh.core.network.dto.CollectionsDataDto
import ir.iraniyaragh.core.network.dto.PopularDataDto
import ir.iraniyaragh.core.network.dto.ProductDetailDataDto
import ir.iraniyaragh.core.network.dto.ProductListDataDto
import ir.iraniyaragh.core.network.dto.PublicAvailabilityDataDto
import ir.iraniyaragh.core.network.dto.SearchClickDto
import ir.iraniyaragh.core.network.dto.SearchClickRequestDto
import ir.iraniyaragh.core.network.dto.SearchDataDto
import ir.iraniyaragh.core.network.dto.ShopDataDto
import ir.iraniyaragh.core.network.dto.StorefrontContactsDataDto
import ir.iraniyaragh.core.network.dto.StorefrontHelperDataDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface CatalogApi {
    @GET("catalog/products")
    suspend fun products(@QueryMap query: Map<String, String>): Response<ApiEnvelope<ProductListDataDto>>

    @GET("catalog/products/{idOrSlug}")
    suspend fun product(@Path("idOrSlug", encoded = true) idOrSlug: String): Response<ApiEnvelope<ProductDetailDataDto>>

    @GET("inventory/public/availability")
    suspend fun availability(@Query("variantIds") variantIds: String): Response<PublicAvailabilityDataDto>

    @GET("catalog/categories/tree")
    suspend fun categoryTree(): Response<ApiEnvelope<CategoryTreeDataDto>>

    @GET("catalog/categories/{id}/filters")
    suspend fun categoryFilters(@Path("id", encoded = true) id: String): Response<ApiEnvelope<CategoryFiltersDataDto>>

    @GET("catalog/brands")
    suspend fun brands(): Response<ApiEnvelope<BrandListDataDto>>

    @GET("catalog/shop")
    suspend fun shopConfig(): Response<ApiEnvelope<ShopDataDto>>

    @GET("catalog/homepage-hero")
    suspend fun homeHero(): Response<ApiEnvelope<BannersDataDto>>

    @GET("catalog/homepage-banners")
    suspend fun homeBanners(): Response<ApiEnvelope<BannersDataDto>>

    @GET("catalog/homepage-collections")
    suspend fun homeCollections(): Response<ApiEnvelope<CollectionsDataDto>>

    @GET("catalog/storefront-helper")
    suspend fun storefrontHelper(): Response<ApiEnvelope<StorefrontHelperDataDto>>

    @GET("catalog/storefront-contacts")
    suspend fun storefrontContacts(): Response<ApiEnvelope<StorefrontContactsDataDto>>

    @GET("search/suggest")
    suspend fun suggest(@QueryMap query: Map<String, String>): Response<ApiEnvelope<SearchDataDto>>

    @GET("search/products")
    suspend fun search(@QueryMap query: Map<String, String>): Response<ApiEnvelope<SearchDataDto>>

    @POST("search/click")
    suspend fun recordClick(@Body input: SearchClickRequestDto): Response<ApiEnvelope<SearchClickDto>>

    @GET("search/popular")
    suspend fun popular(): Response<ApiEnvelope<PopularDataDto>>
}
