package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import java.time.Instant

data class CustomerProjectItem(
    val variantId: String,
    val quantity: Int,
    val sku: String,
    val title: String,
    val productSlug: String?,
)

data class CustomerProject(
    val id: String,
    val title: String,
    val version: Int,
    val updatedAt: Instant,
    val items: List<CustomerProjectItem>,
)

interface CustomerProjectsRepository {
    suspend fun projects(): AppResult<List<CustomerProject>>
    suspend fun saveCart(title: String, cartVersion: Int): AppResult<CustomerProject>
    suspend fun addToCart(id: String, expectedVersion: Int): AppResult<CartView>
}
