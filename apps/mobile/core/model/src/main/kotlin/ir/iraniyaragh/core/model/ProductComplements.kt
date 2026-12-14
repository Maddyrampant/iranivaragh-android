package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

interface ProductComplementsRepository {
    suspend fun complements(productId: String, slug: String): AppResult<List<ProductSummary>>
}

/** Keep only returned public catalog summaries, in the order configured by the server. */
fun orderedProductComplements(productId: String, configured: List<String>, catalog: List<ProductSummary>): List<ProductSummary> {
    val byId = catalog.associateBy { it.id }
    return configured.asSequence().filter { it.isNotBlank() && it != productId }
        .distinct().mapNotNull(byId::get).take(12).toList()
}
