package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.DoorItem
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.BlogPostDto
import ir.iraniyaragh.core.network.dto.BlogPostResultDto
import ir.iraniyaragh.core.network.dto.ContactsDto
import ir.iraniyaragh.core.network.dto.DoorAdjustmentDto
import ir.iraniyaragh.core.network.dto.DoorDraftRequestDto
import ir.iraniyaragh.core.network.dto.DoorMessageRequestDto
import ir.iraniyaragh.core.network.dto.DoorOrderDataDto
import ir.iraniyaragh.core.network.dto.DoorOrderListDto
import ir.iraniyaragh.core.network.dto.DoorOrderRequestDto
import ir.iraniyaragh.core.network.dto.DoorPreviewDataDto
import ir.iraniyaragh.core.network.dto.DoorQuoteSnapshotDto
import ir.iraniyaragh.core.network.dto.DoorTransitionRequestDto
import ir.iraniyaragh.core.network.dto.DoorVersionRequestDto
import ir.iraniyaragh.core.network.dto.DoorVisibilityDto
import ir.iraniyaragh.core.network.dto.FeatureFlagDto
import ir.iraniyaragh.core.network.dto.InvoiceDto
import ir.iraniyaragh.core.network.dto.InvoiceQuoteDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.OwnReviewDto
import ir.iraniyaragh.core.network.dto.PaymentInitiationDataDto
import ir.iraniyaragh.core.network.dto.ReviewEligibilityDto
import ir.iraniyaragh.core.network.dto.ReviewPageDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class Phase5CoreTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `stable keys are deterministic and within server limit`() {
        val first = Phase5Keys.stable("review-create", "slug", "5|title|body")
        val second = Phase5Keys.stable("review-create", "slug", "5|title|body")

        assertEquals(first, second)
        assertTrue(first.startsWith("p5-"))
        assertTrue(first.length <= 128)
        assertFalse(first.any { it.isISOControl() })
        assertTrue(first != Phase5Keys.stable("review-create", "slug", "5|title|other"))
    }

    @Test
    fun `invoice mapper keeps server total untouched`() {
        val invoice = InvoiceDto(
            id = "invoice-1",
            number = "INV-1",
            quote = InvoiceQuoteDto(
                subtotal = MoneyDto("100000"),
                discount = MoneyDto("0"),
                shipping = MoneyDto("0"),
                netAmount = MoneyDto("100000"),
                tax = MoneyDto("0"),
                total = MoneyDto("123450"),
            ),
        )
        val mapped = invoice.toDetail()

        assertEquals("123450", mapped.total)
        assertEquals("INV-1", mapped.number)
    }

    @Test
    fun `blog post mapper maps full post and redirect`() {
        val mapped = BlogPostResultDto(
            post = BlogPostDto(slug = "article", title = "عنوان", bodyHtml = "<p>متن</p>"),
        ).toPost()
        val redirected = BlogPostResultDto(redirectSlug = "new-article").toPost()

        assertEquals("article", mapped.post.slug)
        assertEquals("عنوان", mapped.post.title)
        assertEquals("<p>متن</p>", mapped.bodyHtml)
        assertEquals("new-article", redirected.redirectSlug)
    }

    @Test
    fun `door quote mapper preserves server amounts and adjustments`() {
        val mapped = DoorQuoteSnapshotDto(
            reasons = listOf("MATERIAL_UNAVAILABLE"),
            calculatedTotal = "500000",
            total = "475000",
            adjustments = listOf(DoorAdjustmentDto("DISCOUNT", "-25000")),
            approvalReason = "MANUAL_REVIEW",
        ).toView()

        assertEquals("475000", mapped.total)
        assertEquals(listOf("DISCOUNT" to "-25000"), mapped.adjustments)
        assertEquals("MANUAL_REVIEW", mapped.approvalReason)
    }

    @Test
    fun `support config fails closed for helper and returns when flags fail`() = runTest {
        val repository = SupportRepositoryImpl(
            api = object : SupportApi {
                override suspend fun contacts() = Response.success(
                    ApiEnvelope(ContactsDto()),
                )

                override suspend fun helper(): Response<ApiEnvelope<FeatureFlagDto>> = throw RuntimeException("offline")
                override suspend fun returnsConfig(): Response<ApiEnvelope<FeatureFlagDto>> = throw RuntimeException("offline")
            },
            json = json,
        )

        val result = repository.config() as AppResult.Success

        assertFalse(result.data.helperEnabled)
        assertFalse(result.data.returnsEnabled)
    }

    @Test
    fun `review repository rejects invalid ratings before network call`() = runTest {
        val repository = ReviewRepositoryImpl(
            api = object : ReviewApi {
                override suspend fun list(slug: String, page: Int, sort: String) = throw AssertionError()
                override suspend fun eligibility(slug: String) = throw AssertionError()
                override suspend fun create(
                    slug: String,
                    idempotencyKey: String,
                    body: ReviewRequestDto,
                ) = throw AssertionError()

                override suspend fun update(
                    id: String,
                    idempotencyKey: String,
                    body: ReviewUpdateRequestDto,
                ) = throw AssertionError()
            },
            json = json,
        )

        val result = repository.create("slug", rating = 6, title = null, body = "متن کافی برای نظر")

        assertTrue(result is AppResult.Failure)
        assertEquals(AppErrorKind.VALIDATION, (result as AppResult.Failure).error.kind)
    }

    @Test
    fun `door repository rejects invalid drafts before network call`() = runTest {
        val repository = DoorRepositoryImpl(
            api = object : DoorApi {
                override suspend fun visibility(): Response<ApiEnvelope<DoorVisibilityDto>> = throw AssertionError()
                override suspend fun catalog(): Response<ApiEnvelope<ir.iraniyaragh.core.network.dto.DoorCatalogDto>> = throw AssertionError()
                override suspend fun preview(body: DoorOrderRequestDto) = throw AssertionError()
                override suspend fun list(offset: Int, limit: Int) = throw AssertionError()
                override suspend fun detail(id: String) = throw AssertionError()
                override suspend fun create(idempotencyKey: String, body: DoorOrderRequestDto) = throw AssertionError()
                override suspend fun createDraft(idempotencyKey: String, body: DoorOrderRequestDto) = throw AssertionError()
                override suspend fun editDraft(
                    id: String,
                    idempotencyKey: String,
                    body: DoorDraftRequestDto,
                ) = throw AssertionError()

                override suspend fun submit(id: String, idempotencyKey: String, body: DoorVersionRequestDto) = throw AssertionError()
                override suspend fun accept(id: String, idempotencyKey: String, body: DoorVersionRequestDto) = throw AssertionError()
                override suspend fun cancel(
                    id: String,
                    idempotencyKey: String,
                    body: DoorTransitionRequestDto,
                ) = throw AssertionError()

                override suspend fun message(id: String, idempotencyKey: String, body: DoorMessageRequestDto) = throw AssertionError()
                override suspend fun initiatePayment(id: String, idempotencyKey: String): Response<ApiEnvelope<PaymentInitiationDataDto>> = throw AssertionError()
            },
            json = json,
        )

        val result = repository.createDraft(emptyList<DoorItem>())

        assertTrue(result is AppResult.Failure)
        assertEquals(AppErrorKind.VALIDATION, (result as AppResult.Failure).error.kind)
    }
}
