package ir.iraniyaragh.core.model

data class NotificationItem(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val href: String?,
    val read: Boolean,
    val createdAt: String,
)

data class NotificationPage(
    val items: List<NotificationItem>,
    val unreadCount: Int,
    val nextCursor: String?,
)

data class CreditAccountView(
    val id: String,
    val status: String,
    val creditLimit: String,
    val termsDays: Int,
    val outstanding: String,
    val availableCredit: String,
    val overdue: String,
    val overLimit: Boolean,
)

data class CreditDocumentView(
    val id: String,
    val kind: String,
    val orderId: String?,
    val originalAmount: String,
    val effectivePrincipal: String,
    val outstanding: String,
    val status: String,
    val issuedAt: String,
    val dueAt: String,
)

data class CreditStatementView(
    val account: CreditAccountView?,
    val documents: List<CreditDocumentView>,
    val total: Int,
    val offset: Int,
    val limit: Int,
)

data class CreditReturnView(
    val id: String,
    val orderId: String,
    val kind: String,
    val amount: String,
    val debtCredit: String,
    val refundDue: String,
    val refunded: String,
    val refundRemaining: String,
)

data class InvoiceSummary(
    val id: String,
    val number: String,
    val orderId: String,
    val issuedAt: String,
    val total: String,
)

data class InvoiceLineView(
    val sku: String,
    val title: String,
    val quantity: Int,
    val unitPrice: String,
    val discount: String,
    val netAmount: String,
    val tax: String,
    val total: String,
)

data class InvoiceDetail(
    val id: String,
    val number: String,
    val orderId: String,
    val issuedAt: String,
    val sellerName: String,
    val sellerAddress: String,
    val buyerLabel: String,
    val address: String,
    val shippingTitle: String,
    val taxTreatment: String,
    val subtotal: String,
    val discount: String,
    val shipping: String,
    val netAmount: String,
    val tax: String,
    val total: String,
    val lines: List<InvoiceLineView>,
)

data class InvoicePdfView(
    val documentId: String,
    val status: String,
    val sha256: String?,
    val byteCount: Int?,
    val replayed: Boolean,
)

data class InvoicePdfArtifact(
    val documentId: String,
    val fileName: String,
    val bytes: ByteArray,
    val byteCount: Int,
    val sha256: String?,
)

data class BlogImage(
    val url: String,
    val width: Int,
    val height: Int,
    val alt: String,
)

data class BlogPostSummary(
    val slug: String,
    val title: String,
    val excerpt: String,
    val cover: BlogImage?,
    val tags: List<String>,
    val publishedAt: String,
    val readingMinutes: Int,
)

data class BlogPost(
    val post: BlogPostSummary,
    val bodyHtml: String,
    val sources: List<BlogSource>,
    val redirectSlug: String?,
)

data class BlogSource(
    val title: String,
    val url: String,
    val accessedAt: String,
)

data class BlogPage(
    val items: List<BlogPostSummary>,
    val page: Int,
    val pages: Int,
    val total: Int,
)

data class ReviewSummary(
    val count: Int,
    val average: Double?,
    val counts: List<Int>,
)

data class PublicReview(
    val id: String,
    val rating: Int,
    val title: String?,
    val body: String,
    val authorName: String,
    val publishedAt: String,
    val staffReply: String?,
)

data class ReviewPage(
    val summary: ReviewSummary,
    val items: List<PublicReview>,
    val page: Int,
    val pages: Int,
    val total: Int,
)

data class OwnReview(
    val id: String,
    val rating: Int,
    val title: String?,
    val body: String,
    val status: String,
    val version: Int,
    val moderationNote: String?,
)

data class ReviewEligibility(
    val canReview: Boolean,
    val reason: String,
    val review: OwnReview?,
)

data class SupportConfig(
    val links: List<ContactLink>,
    val helperEnabled: Boolean,
    val returnsEnabled: Boolean,
)

data class DoorTechnicalRange(
    val minWidthMm: Int,
    val maxWidthMm: Int,
    val minHeightMm: Int,
    val maxHeightMm: Int,
)

data class DoorSlot(
    val key: String,
    val title: String,
    val materialIds: List<String>,
    val required: Boolean,
)

data class DoorModelView(
    val id: String,
    val code: String,
    val title: String,
    val type: String,
    val imageUrl: String?,
    val technical: DoorTechnicalRange?,
    val slots: List<DoorSlot>,
)

data class DoorMaterialView(
    val id: String,
    val code: String,
    val title: String,
    val category: String,
    val color: String,
    val unit: String,
    val rate: String?,
    val imageUrl: String?,
)

data class DoorCatalogView(
    val models: List<DoorModelView>,
    val materials: List<DoorMaterialView>,
    val floatingEnabled: Boolean,
    val settingsVersion: Int,
)

data class DoorSelection(
    val slot: String,
    val materialId: String,
)

data class DoorHole(
    val distanceMm: Int,
    val reference: String,
)

data class DoorManufacturing(
    val profileColor: String,
    val handleModel: String?,
    val handleSide: String,
    val hingeSide: String,
    val drillingMode: String,
    val holes: List<DoorHole>,
)

data class DoorItem(
    val modelId: String,
    val widthMm: Int,
    val heightMm: Int,
    val quantity: Int,
    val selections: List<DoorSelection>,
    val manufacturing: DoorManufacturing?,
    val notes: String,
)

data class DoorQuotePart(
    val title: String,
    val amount: String?,
    val materialId: String,
    val unit: String,
)

data class DoorQuoteLine(
    val title: String,
    val quantity: Int,
    val widthMm: Int,
    val heightMm: Int,
    val unitTotal: String?,
    val total: String?,
    val parts: List<DoorQuotePart>,
)

data class DoorQuotePreview(
    val lines: List<DoorQuoteLine>,
    val reasons: List<String>,
    val calculatedTotal: String?,
    val total: String?,
    val adjustments: List<Pair<String, String>>,
    val approvalReason: String?,
)

data class DoorPayment(
    val id: String,
    val amount: String,
    val refunded: String,
    val status: String,
    val quoteId: String?,
    val createdAt: String,
)

data class DoorRecord(
    val id: String,
    val action: String,
    val message: String,
    val createdAt: String,
)

data class DoorAttachment(
    val id: String,
    val filename: String,
    val mime: String,
    val bytes: Int,
)

data class DoorAttachmentDownload(
    val orderId: String,
    val attachmentId: String,
    val fileName: String,
    val mime: String,
    val bytes: ByteArray,
    val byteCount: Int,
)

data class DoorOrderDetail(
    val id: String,
    val number: String,
    val status: String,
    val version: Int,
    val items: List<DoorItem>,
    val quoteTotal: String?,
    val quotes: List<Int>,
    val paid: String,
    val remaining: String?,
    val financialStatus: String,
    val payments: List<DoorPayment>,
    val records: List<DoorRecord>,
    val attachments: List<DoorAttachment>,
    val acceptedQuoteVersion: Int?,
)
