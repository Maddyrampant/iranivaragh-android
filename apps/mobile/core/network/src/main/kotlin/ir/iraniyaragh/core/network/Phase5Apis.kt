package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.BlogListDto
import ir.iraniyaragh.core.network.dto.BlogPostResultDto
import ir.iraniyaragh.core.network.dto.ContactsDto
import ir.iraniyaragh.core.network.dto.CreditReturnListDto
import ir.iraniyaragh.core.network.dto.CreditStatementDto
import ir.iraniyaragh.core.network.dto.DoorAttachmentDataDto
import ir.iraniyaragh.core.network.dto.DoorCatalogDto
import ir.iraniyaragh.core.network.dto.DoorDraftRequestDto
import ir.iraniyaragh.core.network.dto.DoorMessageRequestDto
import ir.iraniyaragh.core.network.dto.DoorOrderDataDto
import ir.iraniyaragh.core.network.dto.DoorOrderListDto
import ir.iraniyaragh.core.network.dto.DoorOrderRequestDto
import ir.iraniyaragh.core.network.dto.DoorPreviewDataDto
import ir.iraniyaragh.core.network.dto.DoorTransitionRequestDto
import ir.iraniyaragh.core.network.dto.DoorVersionRequestDto
import ir.iraniyaragh.core.network.dto.DoorVisibilityDto
import ir.iraniyaragh.core.network.dto.FeatureFlagDto
import ir.iraniyaragh.core.network.dto.InvoiceDto
import ir.iraniyaragh.core.network.dto.InvoiceListDto
import ir.iraniyaragh.core.network.dto.InvoicePdfDto
import ir.iraniyaragh.core.network.dto.NotificationItemDto
import ir.iraniyaragh.core.network.dto.NotificationListDto
import ir.iraniyaragh.core.network.dto.OwnReviewDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDataDto
import ir.iraniyaragh.core.network.dto.ReviewEligibilityDto
import ir.iraniyaragh.core.network.dto.ReviewPageDto
import ir.iraniyaragh.core.network.dto.UnreadCountDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {
    @GET("notifications/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun list(
        @Query("cursor") cursor: String? = null,
        @Query("unread") unread: Boolean? = null,
    ): Response<ApiEnvelope<NotificationListDto>>

    @GET("notifications/me/unread-count")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun unreadCount(): Response<ApiEnvelope<UnreadCountDto>>

    @POST("notifications/me/read-all")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun readAll(): Response<ApiEnvelope<UnreadCountDto>>

    @POST("notifications/me/{id}/read")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun read(@Path("id", encoded = true) id: String): Response<ApiEnvelope<NotificationItemDto>>

    @POST("notifications/me/{id}/unread")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun unread(@Path("id", encoded = true) id: String): Response<ApiEnvelope<NotificationItemDto>>
}

interface CreditApi {
    @GET("customers/me/credit")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun statement(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
    ): Response<ApiEnvelope<CreditStatementDto>>

    @GET("customers/me/credit/orders/{orderId}/returns")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun returns(@Path("orderId", encoded = true) orderId: String): Response<ApiEnvelope<CreditReturnListDto>>
}

interface InvoiceApi {
    @GET("customers/me/invoices")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun list(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
    ): Response<ApiEnvelope<InvoiceListDto>>

    @GET("customers/me/invoices/{id}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun detail(@Path("id", encoded = true) id: String): Response<ApiEnvelope<InvoiceDto>>

    @POST("customers/me/invoices/{id}/pdf")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun requestPdf(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Response<ApiEnvelope<InvoicePdfDto>>

    @GET("customers/me/invoices/{id}/pdf")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun pdfStatus(@Path("id", encoded = true) id: String): Response<ApiEnvelope<InvoicePdfDto>>

    @GET("customers/me/invoices/{id}/pdf/artifact")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun downloadPdf(@Path("id", encoded = true) id: String): Response<okhttp3.ResponseBody>
}

interface BlogApi {
    @GET("blog/posts")
    suspend fun list(@Query("page") page: Int): Response<ApiEnvelope<BlogListDto>>

    @GET("blog/posts/{slug}")
    suspend fun detail(@Path("slug", encoded = true) slug: String): Response<ApiEnvelope<BlogPostResultDto>>
}

interface ReviewApi {
    @GET("reviews/products/{slug}")
    suspend fun list(
        @Path("slug", encoded = true) slug: String,
        @Query("page") page: Int,
        @Query("sort") sort: String,
    ): Response<ApiEnvelope<ReviewPageDto>>

    @GET("reviews/products/{slug}/me")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun eligibility(@Path("slug", encoded = true) slug: String): Response<ApiEnvelope<ReviewEligibilityDto>>

    @POST("reviews/products/{slug}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun create(
        @Path("slug", encoded = true) slug: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: ReviewRequestDto,
    ): Response<ApiEnvelope<OwnReviewDto>>

    @PUT("reviews/mine/{id}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun update(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: ReviewUpdateRequestDto,
    ): Response<ApiEnvelope<OwnReviewDto>>
}

@kotlinx.serialization.Serializable
data class ReviewRequestDto(
    val rating: Int,
    val title: String?,
    val body: String,
)

@kotlinx.serialization.Serializable
data class ReviewUpdateRequestDto(
    val expectedVersion: Int,
    val rating: Int,
    val title: String?,
    val body: String,
)

interface SupportApi {
    @GET("catalog/storefront-contacts")
    suspend fun contacts(): Response<ApiEnvelope<ContactsDto>>

    @GET("catalog/storefront-helper")
    suspend fun helper(): Response<ApiEnvelope<FeatureFlagDto>>

    @GET("returns/public/config")
    suspend fun returnsConfig(): Response<ApiEnvelope<FeatureFlagDto>>
}

interface DoorApi {
    @GET("custom-doors/visibility")
    suspend fun visibility(): Response<ApiEnvelope<DoorVisibilityDto>>

    @GET("custom-doors/catalog")
    suspend fun catalog(): Response<ApiEnvelope<DoorCatalogDto>>

    @POST("custom-doors/quote-preview")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun preview(@Body body: DoorOrderRequestDto): Response<ApiEnvelope<DoorPreviewDataDto>>

    @GET("custom-door-orders")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun list(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
    ): Response<ApiEnvelope<DoorOrderListDto>>

    @GET("custom-door-orders/{id}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun detail(@Path("id", encoded = true) id: String): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun create(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorOrderRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders/drafts")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun createDraft(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorOrderRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @PUT("custom-door-orders/{id}/draft")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun editDraft(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorDraftRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders/{id}/submit")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun submit(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorVersionRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders/{id}/accept")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun accept(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorVersionRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders/{id}/cancel")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun cancel(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorTransitionRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @POST("custom-door-orders/{id}/messages")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun message(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DoorMessageRequestDto,
    ): Response<ApiEnvelope<DoorOrderDataDto>>

    @Multipart
    @POST("custom-door-orders/{id}/files")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun uploadFile(
        @Path("id", encoded = true) id: String,
        @Part file: okhttp3.MultipartBody.Part,
    ): Response<ApiEnvelope<DoorAttachmentDataDto>>

    @GET("custom-door-orders/{id}/files/{fileId}")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun downloadFile(
        @Path("id", encoded = true) id: String,
        @Path("fileId", encoded = true) fileId: String,
    ): Response<okhttp3.ResponseBody>

    @POST("custom-door-orders/{id}/payment")
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    suspend fun initiatePayment(
        @Path("id", encoded = true) id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Response<ApiEnvelope<PaymentInitiationDataDto>>
}
