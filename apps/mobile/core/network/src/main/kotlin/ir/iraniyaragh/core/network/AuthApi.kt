package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.SessionIdentity
import retrofit2.http.Tag
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.CustomerAccountDataDto
import ir.iraniyaragh.core.network.dto.CustomerAddressesRequestDto
import ir.iraniyaragh.core.network.dto.CustomerUpdateRequestDto
import ir.iraniyaragh.core.network.dto.EmptyDataDto
import ir.iraniyaragh.core.network.dto.MeDataDto
import ir.iraniyaragh.core.network.dto.NativeCredentialsDto
import ir.iraniyaragh.core.network.dto.NativeSessionDataDto
import ir.iraniyaragh.core.network.dto.OtpChallengeDataDto
import ir.iraniyaragh.core.network.dto.OtpRequestDto
import ir.iraniyaragh.core.network.dto.OtpVerifyRequestDto
import ir.iraniyaragh.core.network.dto.SessionsDataDto
import ir.iraniyaragh.core.network.dto.WishlistDataDto
import ir.iraniyaragh.core.network.dto.WishlistMergeRequestDto
import ir.iraniyaragh.core.network.dto.WishlistSetRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AuthApi {
    @POST("auth/customer/otp/request")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun requestOtp(@Body body: OtpRequestDto): Response<ApiEnvelope<OtpChallengeDataDto>>

    @POST("auth/customer/otp/verify")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun verifyOtp(@Body body: OtpVerifyRequestDto): Response<ApiEnvelope<NativeSessionDataDto>>

    @POST("auth/native/refresh")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun refresh(@Body body: NativeCredentialsDto): Response<ApiEnvelope<NativeSessionDataDto>>

    @POST("auth/native/logout")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun logout(@Body body: NativeCredentialsDto): Response<ApiEnvelope<EmptyDataDto>>

    @GET("auth/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun me(): Response<ApiEnvelope<MeDataDto>>

    @GET("auth/sessions")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun sessions(): Response<ApiEnvelope<SessionsDataDto>>

    @DELETE("auth/sessions/{sessionId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun deleteSession(@Path("sessionId", encoded = true) sessionId: String): Response<ApiEnvelope<EmptyDataDto>>
}

interface CustomerProfileApi {
    @GET("customers/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun get(): Response<ApiEnvelope<CustomerAccountDataDto>>

    @PUT("customers/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun initialize(): Response<ApiEnvelope<CustomerAccountDataDto>>

    @PATCH("customers/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun update(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CustomerUpdateRequestDto,
    ): Response<ApiEnvelope<CustomerAccountDataDto>>

    @PUT("customers/me/addresses")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun replaceAddresses(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CustomerAddressesRequestDto,
    ): Response<ApiEnvelope<CustomerAccountDataDto>>
}

interface WishlistApi {
    @GET("wishlist")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun list(@Tag owner: SessionIdentity): Response<ApiEnvelope<WishlistDataDto>>

    @PUT("wishlist")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun set(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: WishlistSetRequestDto,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<WishlistDataDto>>

    @POST("wishlist/merge")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun merge(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: WishlistMergeRequestDto,
        @Tag owner: SessionIdentity,
    ): Response<ApiEnvelope<WishlistDataDto>>
}
