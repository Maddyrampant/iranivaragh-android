package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.CartDataDto
import ir.iraniyaragh.core.network.dto.CartMergeDataDto
import ir.iraniyaragh.core.network.dto.CartMutationRequestDto
import ir.iraniyaragh.core.network.dto.CheckoutDataDto
import ir.iraniyaragh.core.network.dto.CheckoutPreviewDataDto
import ir.iraniyaragh.core.network.dto.CheckoutPreviewRequestDto
import ir.iraniyaragh.core.network.dto.CheckoutRequestDto
import ir.iraniyaragh.core.network.dto.CouponRequestDto
import ir.iraniyaragh.core.network.dto.OrderCancelDataDto
import ir.iraniyaragh.core.network.dto.OrderDetailDataDto
import ir.iraniyaragh.core.network.dto.OrderListDataDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDataDto
import ir.iraniyaragh.core.network.dto.PaymentVerificationDataDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

interface GuestCartApi {
    @POST("guest-cart/session")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun createSession(): Response<Unit>

    @GET("guest-cart")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun get(): Response<ApiEnvelope<CartDataDto>>

    @POST("guest-cart/lines")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun add(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CartMutationRequestDto,
    ): Response<ApiEnvelope<CartDataDto>>

    @PUT("guest-cart/lines/{variantId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun set(
        @Path("variantId", encoded = true) variantId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CartMutationRequestDto,
    ): Response<ApiEnvelope<CartDataDto>>

    @DELETE("guest-cart/lines/{variantId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun remove(
        @Path("variantId", encoded = true) variantId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Response<ApiEnvelope<CartDataDto>>
}

interface CartApi {
    @GET("cart")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun get(@Tag owner: SessionIdentity): Response<ApiEnvelope<CartDataDto>>

    @POST("cart/lines")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun add(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CartMutationRequestDto,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<CartDataDto>>

    @PUT("cart/lines/{variantId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun set(
        @Path("variantId", encoded = true) variantId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CartMutationRequestDto,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<CartDataDto>>

    @DELETE("cart/lines/{variantId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun remove(
        @Path("variantId", encoded = true) variantId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<CartDataDto>>

    @POST("cart/reorder/{orderId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun reorder(
        @Path("orderId") orderId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<CartDataDto>>

    @PUT("cart/coupon")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun applyCoupon(@Body body: CouponRequestDto, @Tag owner: SessionIdentity): Response<ApiEnvelope<CartDataDto>>

    @DELETE("cart/coupon")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun removeCoupon(@Tag owner: SessionIdentity): Response<ApiEnvelope<CartDataDto>>

    @POST("cart/merge-guest")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun mergeGuest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<CartMergeDataDto>>
}

interface CheckoutApi {
    @GET("checkout/destinations")
    @Headers("Cache-Control: no-cache")
    suspend fun destinations(): Response<ApiEnvelope<ir.iraniyaragh.core.network.dto.DeliveryGeographyDto>>

    @POST("checkout/preview")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun preview(@Body body: CheckoutPreviewRequestDto): Response<ApiEnvelope<CheckoutPreviewDataDto>>

    @POST("checkout")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun create(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CheckoutRequestDto,
    ): Response<ApiEnvelope<CheckoutDataDto>>
}

interface OrderApi {
    @GET("orders")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun list(
        @Query("page") page: Int,
        @Query("perPage") perPage: Int,
    ): Response<ApiEnvelope<OrderListDataDto>>

    @GET("orders/{orderId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun detail(@Path("orderId", encoded = true) orderId: String): Response<ApiEnvelope<OrderDetailDataDto>>

    @POST("orders/{orderId}/cancel")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun cancel(
        @Path("orderId", encoded = true) orderId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Response<ApiEnvelope<OrderCancelDataDto>>
}

interface PaymentApi {
    @POST("orders/{orderId}/pay")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun initiate(
        @Path("orderId", encoded = true) orderId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Response<ApiEnvelope<PaymentInitiationDataDto>>
}

interface PaymentCallbackApi {
    @GET("payments/zarinpal/callback")
    @Headers(
        "Accept: application/json",
        "Cache-Control: no-store",
        "Pragma: no-cache",
    )
    suspend fun verify(
        @Query("Authority") authority: String,
        @Query("Status") status: String?,
    ): Response<ApiEnvelope<PaymentVerificationDataDto>>
}
