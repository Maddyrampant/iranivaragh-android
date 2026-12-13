package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

data class PublicEstimateRequest(val variantId: String, val quantity: Int)
data class PublicPricePoint(val quantity: Int, val lineTotal: Money, val unitPrice: Money?, val tierSaving: Money)
data class PublicLineEstimate(
    val request: PublicEstimateRequest,
    val current: PublicPricePoint?,
    val tiers: List<PublicPricePoint>,
    val needsDestination: Boolean,
)

interface PublicCommerceEstimateRepository {
    suspend fun estimate(request: PublicEstimateRequest): AppResult<PublicLineEstimate>
}
