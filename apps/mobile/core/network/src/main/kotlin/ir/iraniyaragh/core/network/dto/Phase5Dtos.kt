package ir.iraniyaragh.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class NotificationItemDto(
    val id: String,
    val kind: String = "",
    val title: String = "",
    val body: String = "",
    val href: String? = null,
    val read: Boolean = false,
    val createdAt: String = "",
)

@Serializable
data class NotificationListDto(
    val items: List<NotificationItemDto> = emptyList(),
    val unreadCount: Int = 0,
    val nextCursor: String? = null,
)

@Serializable
data class UnreadCountDto(val unreadCount: Int = 0)

@Serializable
data class CreditAccountDto(
    val id: String,
    val status: String = "ACTIVE",
    val creditLimit: MoneyDto,
    val termsDays: Int = 0,
    val outstanding: MoneyDto,
    val availableCredit: MoneyDto,
    val overdue: MoneyDto,
    val overLimit: Boolean = false,
)

@Serializable
data class CreditDocumentDto(
    val id: String,
    val kind: String = "SALE",
    val orderId: String? = null,
    val originalAmount: MoneyDto,
    val effectivePrincipal: MoneyDto,
    val outstanding: MoneyDto,
    val status: String = "UNPAID",
    val issuedAt: String = "",
    val dueAt: String = "",
)

@Serializable
data class CreditStatementDto(
    val account: CreditAccountDto? = null,
    val documents: List<CreditDocumentDto> = emptyList(),
    val total: Int = 0,
    val offset: Int = 0,
    val limit: Int = 25,
)

@Serializable
data class CreditReturnDto(
    val id: String,
    val orderId: String = "",
    val kind: String = "RETURN",
    val amount: MoneyDto,
    val debtCredit: MoneyDto,
    val refundDue: MoneyDto,
    val refunded: MoneyDto,
    val refundRemaining: MoneyDto,
)

@Serializable
data class CreditReturnListDto(val items: List<CreditReturnDto> = emptyList())

@Serializable
data class InvoiceSummaryDto(
    val id: String,
    val number: String = "",
    val orderId: String = "",
    val issuedAt: String = "",
    val total: MoneyDto,
)

@Serializable
data class InvoiceListDto(
    val items: List<InvoiceSummaryDto> = emptyList(),
    val count: Int = 0,
    val offset: Int = 0,
    val limit: Int = 25,
)

@Serializable
data class InvoiceSellerDto(
    val name: String = "",
    val address: String = "",
    val contact: String = "",
)

@Serializable
data class InvoiceAddressDto(
    val provinceCode: String = "",
    val city: String = "",
    val address: String = "",
    val postalCode: String = "",
    val recipient: String = "",
    val mobile: String = "",
)

@Serializable
data class InvoiceTaxPolicyDto(
    val treatment: String = "EXCLUSIVE",
    val rateBps: Int = 0,
    val exemptionReason: String? = null,
    val shippingTaxable: Boolean = false,
)

@Serializable
data class InvoiceQuoteDto(
    val subtotal: MoneyDto,
    val discount: MoneyDto,
    val shipping: MoneyDto,
    val netAmount: MoneyDto,
    val tax: MoneyDto,
    val total: MoneyDto,
)

@Serializable
data class InvoiceLineDto(
    val sku: String = "",
    val title: String = "",
    val quantity: Int = 0,
    val unitPrice: MoneyDto,
    val discount: MoneyDto,
    val netAmount: MoneyDto,
    val tax: MoneyDto,
    val total: MoneyDto,
)

@Serializable
data class InvoiceDto(
    val id: String,
    val number: String = "",
    val orderId: String = "",
    val issuedAt: String = "",
    val seller: InvoiceSellerDto = InvoiceSellerDto(),
    val buyerLabel: String = "",
    val address: InvoiceAddressDto = InvoiceAddressDto(),
    val shippingTitle: String = "",
    val taxPolicy: InvoiceTaxPolicyDto = InvoiceTaxPolicyDto(),
    val quote: InvoiceQuoteDto,
    val lines: List<InvoiceLineDto> = emptyList(),
)

@Serializable
data class InvoicePdfDto(
    val documentId: String,
    val status: String = "PENDING",
    val sha256: String? = null,
    val byteCount: Int? = null,
    val replayed: Boolean = false,
)

@Serializable
data class BlogImageDto(
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val alt: String = "",
)

@Serializable
data class BlogSourceDto(
    val title: String = "",
    val url: String = "",
    val accessedAt: String = "",
)

@Serializable
data class BlogSummaryDto(
    val slug: String,
    val title: String = "",
    val excerpt: String = "",
    val cover: BlogImageDto? = null,
    val tags: List<String> = emptyList(),
    val publishedAt: String = "",
    val readingMinutes: Int = 0,
)

@Serializable
data class BlogListDto(
    val items: List<BlogSummaryDto> = emptyList(),
    val meta: PageMetaDto = PageMetaDto(page = 1, perPage = 0, total = 0, pages = 0),
)

@Serializable
data class BlogPostDto(
    val slug: String,
    val title: String = "",
    val excerpt: String = "",
    val cover: BlogImageDto? = null,
    val tags: List<String> = emptyList(),
    val publishedAt: String = "",
    val updatedAt: String = "",
    val readingMinutes: Int = 0,
    val bodyHtml: String = "",
    val sources: List<BlogSourceDto> = emptyList(),
)

@Serializable
data class BlogPostResultDto(
    val post: BlogPostDto? = null,
    val redirectSlug: String? = null,
)

@Serializable
data class ReviewSummaryDto(
    val count: Int = 0,
    val average: Double? = null,
    val counts: List<Int> = emptyList(),
)

@Serializable
data class PublicReviewDto(
    val id: String,
    val rating: Int = 0,
    val title: String? = null,
    val body: String = "",
    val authorName: String = "",
    val publishedAt: String = "",
    val staffReply: String? = null,
)

@Serializable
data class ReviewPageDto(
    val summary: ReviewSummaryDto = ReviewSummaryDto(),
    val items: List<PublicReviewDto> = emptyList(),
    val meta: PageMetaDto = PageMetaDto(page = 1, perPage = 0, total = 0, pages = 0),
)

@Serializable
data class OwnReviewDto(
    val id: String,
    val rating: Int = 0,
    val title: String? = null,
    val body: String = "",
    val status: String = "PENDING",
    val version: Int = 1,
    val moderationNote: String? = null,
)

@Serializable
data class ReviewEligibilityDto(
    val canReview: Boolean = false,
    val reason: String = "NOT_PURCHASED",
    val review: OwnReviewDto? = null,
)

@Serializable
data class ContactLinkDto(
    val id: String,
    val channel: String = "other",
    val label: String = "",
    val value: String = "",
)

@Serializable
data class ContactsDto(val links: List<ContactLinkDto> = emptyList())

@Serializable
data class FeatureFlagDto(val enabled: Boolean = false)

@Serializable
data class DoorTechnicalDto(
    val minWidthMm: Int = 0,
    val maxWidthMm: Int = 0,
    val minHeightMm: Int = 0,
    val maxHeightMm: Int = 0,
)

@Serializable
data class DoorSlotDto(
    val key: String,
    val title: String = "",
    val materialIds: List<String> = emptyList(),
    val required: Boolean = false,
)

@Serializable
data class DoorModelConfigurationDto(
    val technical: DoorTechnicalDto? = null,
    val slots: List<DoorSlotDto> = emptyList(),
)

@Serializable
data class DoorModelDto(
    val id: String,
    val code: String = "",
    val title: String = "",
    val type: String = "FORMLEX",
    val imageUrl: String? = null,
    val configuration: DoorModelConfigurationDto = DoorModelConfigurationDto(),
)

@Serializable
data class DoorMaterialConfigurationDto(
    val color: String = "",
    val unit: String = "EACH",
    val rate: String? = null,
)

@Serializable
data class DoorMaterialDto(
    val id: String,
    val code: String = "",
    val title: String = "",
    val category: String = "SERVICE",
    val imageUrl: String? = null,
    val configuration: DoorMaterialConfigurationDto = DoorMaterialConfigurationDto(),
)

@Serializable
data class DoorCatalogDto(
    val models: List<DoorModelDto> = emptyList(),
    val materials: List<DoorMaterialDto> = emptyList(),
    val floatingEnabled: Boolean = false,
    val settingsVersion: Int = 0,
)

@Serializable
data class DoorVisibilityDto(val enabled: Boolean = false)

@Serializable
data class DoorHoleDto(val distanceMm: Int = 0, val reference: String = "TOP")

@Serializable
data class DoorManufacturingDto(
    val profileColor: String = "BLACK",
    val handleModel: String? = null,
    val handleSide: String = "RIGHT",
    val hingeSide: String = "RIGHT",
    val drillingMode: String = "STANDARD",
    val holes: List<DoorHoleDto> = emptyList(),
)

@Serializable
data class DoorSelectionDto(val slot: String, val materialId: String)

@Serializable
data class DoorItemDto(
    val modelId: String,
    val widthMm: Int = 0,
    val heightMm: Int = 0,
    val quantity: Int = 1,
    val selections: List<DoorSelectionDto> = emptyList(),
    val manufacturing: DoorManufacturingDto? = null,
    val notes: String = "",
)

@Serializable
data class DoorOrderRequestDto(val items: List<DoorItemDto>)

@Serializable
data class DoorDraftRequestDto(val items: List<DoorItemDto>, val expectedVersion: Int)

@Serializable
data class DoorVersionRequestDto(val expectedVersion: Int)

@Serializable
data class DoorMessageRequestDto(val message: String)

@Serializable
data class DoorTransitionRequestDto(val expectedVersion: Int, val status: String, val reason: String)

@Serializable
data class DoorQuotePartDto(
    val title: String = "",
    val amount: String? = null,
    val materialId: String = "",
    val unit: String = "",
)

@Serializable
data class DoorQuoteLineDto(
    val title: String = "",
    val quantity: Int = 0,
    val widthMm: Int = 0,
    val heightMm: Int = 0,
    val unitTotal: String? = null,
    val total: String? = null,
    val parts: List<DoorQuotePartDto> = emptyList(),
)

@Serializable
data class DoorAdjustmentDto(val title: String = "", val amount: String = "0")

@Serializable
data class DoorQuoteSnapshotDto(
    val lines: List<DoorQuoteLineDto> = emptyList(),
    val reasons: List<String> = emptyList(),
    val calculatedTotal: String? = null,
    val total: String? = null,
    val adjustments: List<DoorAdjustmentDto> = emptyList(),
    val approvalReason: String? = null,
)

@Serializable
data class DoorQuoteDto(
    val id: String = "",
    val version: Int = 0,
    val approved: Boolean = false,
    val snapshot: DoorQuoteSnapshotDto = DoorQuoteSnapshotDto(),
    val createdAt: String = "",
)

@Serializable
data class DoorPaymentDto(
    val id: String,
    val amount: String = "0",
    val refunded: String = "0",
    val status: String = "",
    val quoteId: String? = null,
    val createdAt: String = "",
)

@Serializable
data class DoorRecordDto(
    val id: String,
    val action: String = "",
    val message: String = "",
    val createdAt: String = "",
)

@Serializable
data class DoorAttachmentDto(
    val id: String,
    val filename: String = "",
    val mime: String = "",
    val bytes: Int = 0,
)

@Serializable
data class DoorOrderDto(
    val id: String,
    val number: String = "",
    val status: String = "DRAFT",
    val version: Int = 1,
    val customerAcceptedQuoteVersion: Int? = null,
    val items: List<DoorItemDto> = emptyList(),
    val quote: DoorQuoteDto = DoorQuoteDto(),
    val quotes: List<DoorQuoteDto> = emptyList(),
    val paid: String = "0",
    val remaining: String? = null,
    val financialStatus: String = "UNPRICED",
    val payments: List<DoorPaymentDto> = emptyList(),
    val records: List<DoorRecordDto> = emptyList(),
    val attachments: List<DoorAttachmentDto> = emptyList(),
)

@Serializable
data class DoorOrderDataDto(val order: DoorOrderDto)

@Serializable
data class DoorAttachmentDataDto(val attachment: DoorAttachmentDto)

@Serializable
data class DoorOrderListDto(
    val items: List<DoorOrderDto> = emptyList(),
    val count: Int = 0,
    val offset: Int = 0,
    val limit: Int = 25,
)

@Serializable
data class DoorPreviewDataDto(val quote: DoorQuoteSnapshotDto)
