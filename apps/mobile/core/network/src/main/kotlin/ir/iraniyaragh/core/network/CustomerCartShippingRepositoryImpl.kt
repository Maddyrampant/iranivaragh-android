package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.CustomerCartShippingRepository
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import javax.inject.Inject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Tag

interface CustomerCartShippingApi {
    @POST("commerce/estimate/customer")
    @Headers("Cache-Control: no-store")
    suspend fun estimate(@Body input: CustomerCartShippingInputDto, @Tag owner: SessionIdentity):
        Response<ApiEnvelope<PublicEstimateDataDto>>
}

@Serializable data class ExistingCartBasketDto(val cart: Boolean)
@Serializable data class CustomerCartShippingInputDto(
    val basket: ExistingCartBasketDto,
    val destination: PublicEstimateDestinationDto,
)

class CustomerCartShippingRepositoryImpl @Inject constructor(
    private val api: CustomerCartShippingApi,
    private val sessionManager: SessionManager,
    private val json: Json,
) : CustomerCartShippingRepository {
    override suspend fun estimateShipping(
        owner: SessionIdentity,
        expectedLines: List<PublicEstimateRequest>,
        destination: DeliveryDestination,
    ): AppResult<BasketShippingEstimate> {
        fun sessionChanged() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "AUTH_SESSION_INVALID"))
        if (sessionManager.sessionState.value != owner) return sessionChanged()
        val checked = basketEstimateInputOrNull(expectedLines, destination)?.destination
            ?: return AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_REQUEST"))
        val result = executeEnvelope(json, { api.estimate(CustomerCartShippingInputDto(ExistingCartBasketDto(true), checked), owner) }) {
            it.toBasketShippingOrNull(expectedLines, destination)
        }
        // The estimate cannot be reused for a different account or for a different server cart.
        return if (sessionManager.sessionState.value == owner) result else sessionChanged()
    }
}
