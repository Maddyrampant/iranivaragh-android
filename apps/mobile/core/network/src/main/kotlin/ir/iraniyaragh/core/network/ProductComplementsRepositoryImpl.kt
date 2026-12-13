package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.ProductComplementsRepository
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.orderedProductComplements
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import javax.inject.Inject

@Serializable data class ProductComplementsDto(val items: List<ComplementReferenceDto>)
@Serializable data class ComplementReferenceDto(val id: String)

interface ProductComplementsApi {
    @GET("catalog/products/{slug}/complements")
    suspend fun complements(@Path("slug") slug: String): Response<ApiEnvelope<ProductComplementsDto>>
}

class ProductComplementsRepositoryImpl @Inject constructor(
    private val api: ProductComplementsApi,
    private val catalog: CatalogRepository,
    private val json: Json,
) : ProductComplementsRepository {
    override suspend fun complements(productId: String, slug: String): AppResult<List<ProductSummary>> {
        if (slug.isBlank() || slug.length > 250) return AppResult.Failure(AppError(AppErrorKind.VALIDATION))
        val references = executeEnvelope(json, { api.complements(slug) }) { response ->
            response.items.map { it.id }.filter { it.isNotBlank() && it != productId }.distinct().take(12)
        }
        return when (references) {
            is AppResult.Failure -> references
            is AppResult.Success -> {
                val ids = references.data
                if (ids.isEmpty()) return AppResult.Success(emptyList())
                when (val products = catalog.products(ProductQuery(perPage = ids.size, ids = ids))) {
                    is AppResult.Failure -> products
                    is AppResult.Success -> AppResult.Success(orderedProductComplements(productId, ids, products.data.items))
                }
            }
        }
    }
}
