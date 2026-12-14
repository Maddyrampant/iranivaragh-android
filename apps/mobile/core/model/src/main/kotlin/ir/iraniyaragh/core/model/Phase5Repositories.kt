package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult

interface NotificationRepository {
    suspend fun list(cursor: String? = null, unreadOnly: Boolean = false): AppResult<NotificationPage>
    suspend fun unreadCount(): AppResult<Int>
    suspend fun markAllRead(): AppResult<Int>
    suspend fun setRead(id: String, read: Boolean): AppResult<NotificationItem>
}

interface CreditRepository {
    suspend fun statement(offset: Int = 0, limit: Int = 25): AppResult<CreditStatementView>
    suspend fun returns(orderId: String): AppResult<List<CreditReturnView>>
}

interface InvoiceRepository {
    suspend fun list(offset: Int = 0, limit: Int = 25): AppResult<List<InvoiceSummary>>
    suspend fun detail(id: String): AppResult<InvoiceDetail>
    suspend fun requestPdf(id: String): AppResult<InvoicePdfView>
    suspend fun pdfStatus(id: String): AppResult<InvoicePdfView>
    suspend fun downloadPdf(id: String, fallbackNumber: String): AppResult<InvoicePdfArtifact>
}

interface BlogRepository {
    suspend fun list(page: Int = 1): AppResult<BlogPage>
    suspend fun detail(slug: String): AppResult<BlogPost>
}

interface ReviewRepository {
    suspend fun list(slug: String, page: Int = 1, sort: String = "newest"): AppResult<ReviewPage>
    suspend fun eligibility(slug: String): AppResult<ReviewEligibility>
    suspend fun create(slug: String, rating: Int, title: String?, body: String): AppResult<OwnReview>
    suspend fun update(id: String, expectedVersion: Int, rating: Int, title: String?, body: String): AppResult<OwnReview>
}

interface SupportRepository {
    suspend fun config(): AppResult<SupportConfig>
}

interface DoorRepository {
    suspend fun visibility(): AppResult<Boolean>
    suspend fun catalog(): AppResult<DoorCatalogView>
    suspend fun preview(items: List<DoorItem>): AppResult<DoorQuotePreview>
    suspend fun list(offset: Int = 0, limit: Int = 25): AppResult<List<DoorOrderDetail>>
    suspend fun detail(id: String): AppResult<DoorOrderDetail>
    suspend fun create(items: List<DoorItem>): AppResult<DoorOrderDetail>
    suspend fun createDraft(items: List<DoorItem>): AppResult<DoorOrderDetail>
    suspend fun editDraft(id: String, expectedVersion: Int, items: List<DoorItem>): AppResult<DoorOrderDetail>
    suspend fun submit(id: String, expectedVersion: Int): AppResult<DoorOrderDetail>
    suspend fun accept(id: String, expectedVersion: Int): AppResult<DoorOrderDetail>
    suspend fun cancel(id: String, expectedVersion: Int, reason: String): AppResult<DoorOrderDetail>
    suspend fun message(id: String, message: String): AppResult<DoorOrderDetail>
    suspend fun uploadAttachment(id: String, fileName: String, mime: String, bytes: ByteArray): AppResult<DoorAttachment>
    suspend fun downloadAttachment(id: String, fileId: String, fallbackName: String): AppResult<DoorAttachmentDownload>
    suspend fun initiatePayment(id: String): AppResult<PaymentInitiation>
}
