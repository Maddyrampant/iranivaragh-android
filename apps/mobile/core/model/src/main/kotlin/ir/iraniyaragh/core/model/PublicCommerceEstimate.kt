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

sealed interface BasketShippingEstimate {
    data object NotOffered : BasketShippingEstimate
    data object ChooseDestination : BasketShippingEstimate
    data class Free(val methodTitle: String) : BasketShippingEstimate
    data class Progress(
        val methodTitle: String,
        val remainingAmount: Money,
        val remainingQuantity: Int,
        val percent: Int,
    ) : BasketShippingEstimate
}

interface PublicCommerceEstimateRepository {
    suspend fun estimateShipping(
        lines: List<PublicEstimateRequest>,
        destination: DeliveryDestination?,
    ): AppResult<BasketShippingEstimate>

    suspend fun estimate(request: PublicEstimateRequest): AppResult<PublicLineEstimate>
}


/** Uses the signed customer's server-side cart, rather than an anonymous quote for matching lines. */
interface CustomerCartShippingRepository {
    suspend fun estimateShipping(
        owner: SessionIdentity,
        expectedLines: List<PublicEstimateRequest>,
        destination: DeliveryDestination,
    ): AppResult<BasketShippingEstimate>
}
