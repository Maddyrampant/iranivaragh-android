package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.getOrNull
import ir.iraniyaragh.core.model.BlogRepository
import ir.iraniyaragh.core.model.CreditRepository
import ir.iraniyaragh.core.model.DoorItem
import ir.iraniyaragh.core.model.DoorAttachmentPolicy
import ir.iraniyaragh.core.model.DoorRepository
import ir.iraniyaragh.core.model.InvoiceRepository
import ir.iraniyaragh.core.model.NotificationRepository
import ir.iraniyaragh.core.model.PaymentInitiation
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ir.iraniyaragh.core.model.ReviewRepository
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.model.SupportRepository
import kotlinx.serialization.json.Json
import javax.inject.Named

class NotificationRepositoryImpl(
    private val api: NotificationApi,
    private val json: Json,
) : NotificationRepository {
    override suspend fun list(cursor: String?, unreadOnly: Boolean) = executeEnvelope(
        json = json,
        call = { api.list(cursor = cursor, unread = unreadOnly.takeIf { it }) },
        transform = { it.toPage() },
    )

    override suspend fun unreadCount() = executeEnvelope(
        json = json,
        call = { api.unreadCount() },
        transform = { it.unreadCount },
    )

    override suspend fun markAllRead() = executeEnvelope(
        json = json,
        call = { api.readAll() },
        transform = { it.unreadCount },
    )

    override suspend fun setRead(id: String, read: Boolean) = executeEnvelope(
        json = json,
        call = { if (read) api.read(id) else api.unread(id) },
        transform = { it.toItem().takeIf { item -> item.id == id && item.read == read } },
    )
}

class CreditRepositoryImpl(
    private val api: CreditApi,
    private val json: Json,
) : CreditRepository {
    override suspend fun statement(offset: Int, limit: Int) = executeEnvelope(
        json = json,
        call = { api.statement(offset.coerceIn(0, 1_000_000), limit.coerceIn(1, 100)) },
        transform = { it.toView() },
    )

    override suspend fun returns(orderId: String) = executeEnvelope(
        json = json,
        call = { api.returns(orderId) },
        transform = { data -> data.items.map { it.toView() } },
    )
}

class InvoiceRepositoryImpl(
    private val api: InvoiceApi,
    private val json: Json,
) : InvoiceRepository {
    override suspend fun list(offset: Int, limit: Int) = executeEnvelope(
        json = json,
        call = { api.list(offset.coerceIn(0, 1_000_000), limit.coerceIn(1, 100)) },
        transform = { it.toSummaries() },
    )

    override suspend fun detail(id: String) = executeEnvelope(
        json = json,
        call = { api.detail(id) },
        transform = { it.toDetail() },
    )

    override suspend fun requestPdf(id: String) = executeEnvelope(
        json = json,
        call = { api.requestPdf(id, Phase5Keys.stable("invoice-pdf", id, "request")) },
        transform = { it.toView() },
    )

    override suspend fun pdfStatus(id: String) = executeEnvelope(
        json = json,
        call = { api.pdfStatus(id) },
        transform = { it.toView() },
    )

    override suspend fun downloadPdf(id: String, fallbackNumber: String): AppResult<ir.iraniyaragh.core.model.InvoicePdfArtifact> = try {
        val response = api.downloadPdf(id)
        if (!response.isSuccessful) {
            AppResult.Failure(ApiErrors.from(response, json))
        } else {
            val body = response.body()
            if (body == null) {
                AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "CONTRACT_VIOLATION", message = "Unexpected response contract"))
            } else {
                val bytes = body.use { it.bytes() }
                if (bytes.isEmpty()) {
                    AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVOICE_PDF_EMPTY"))
                } else {
                    val serverSha256 = response.headers()["X-Content-SHA256"]?.lowercase()
                    val computedSha256 = sha256Hex(bytes)
                    if (serverSha256 != null && serverSha256 != computedSha256) {
                        AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVOICE_PDF_DIGEST_MISMATCH"))
                    } else {
                        val disposition = response.headers()["Content-Disposition"].orEmpty()
                        val rawName = CONTENT_DISPOSITION_FILENAME.find(disposition)?.groupValues?.getOrNull(1)
                        val safeNumber = fallbackNumber.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifBlank { "invoice" }
                        val fileName = rawName
                            ?.takeIf { SAFE_INVOICE_FILE_NAME.matches(it) }
                            ?: "iranyaragh-invoice-$safeNumber.pdf"
                        AppResult.Success(
                            ir.iraniyaragh.core.model.InvoicePdfArtifact(
                                documentId = id,
                                fileName = fileName,
                                bytes = bytes,
                                byteCount = bytes.size,
                                sha256 = serverSha256 ?: computedSha256,
                            ),
                        )
                    }
                }
            }
        }
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Throwable) {
        AppResult.Failure(ApiErrors.from(error))
    }
}

private val CONTENT_DISPOSITION_FILENAME = Regex("""filename="([^"]+)"""")
private val UTF8_FILENAME = Regex("""filename\*=UTF-8''([^;]+)""")
private val SAFE_INVOICE_FILE_NAME = Regex("""[A-Za-z0-9._-]+\.pdf""")

private fun sha256Hex(bytes: ByteArray): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
    val hex = CharArray(digest.size * 2)
    val chars = "0123456789abcdef"
    var index = 0
    digest.forEach { byte ->
        val value = byte.toInt() and 0xff
        hex[index++] = chars[value ushr 4]
        hex[index++] = chars[value and 0x0f]
    }
    return String(hex)
}

private fun decodeUtf8FileName(value: String): String = runCatching {
    java.net.URLDecoder.decode(value, Charsets.UTF_8.name())
}.getOrDefault(value)

private fun sanitizeFileName(value: String): String = value
    .substringAfterLast('/')
    .substringAfterLast('\\')
    .filter { it.code >= 32 && it.code != 127 && it != '/' && it != '\\' }
    .trim()
    .take(150)

class BlogRepositoryImpl(
    private val api: BlogApi,
    private val json: Json,
    @Named("appOrigin") private val appOrigin: String,
) : BlogRepository {
    override suspend fun list(page: Int) = executeEnvelope(
        json = json,
        call = { api.list(page.coerceIn(1, 100_000)) },
        transform = { it.toPage().withOrigin(appOrigin) },
    )

    override suspend fun detail(slug: String) = executeEnvelope(
        json = json,
        call = { api.detail(slug) },
        transform = { it.toPost().withOrigin(appOrigin) },
    )
}

class ReviewRepositoryImpl(
    private val api: ReviewApi,
    private val json: Json,
) : ReviewRepository {
    override suspend fun list(slug: String, page: Int, sort: String) = executeEnvelope(
        json = json,
        call = { api.list(slug, page.coerceIn(1, 100_000), sort) },
        transform = { it.toView() },
    )

    override suspend fun eligibility(slug: String) = executeEnvelope(
        json = json,
        call = { api.eligibility(slug) },
        transform = { it.toView() },
    )

    override suspend fun create(slug: String, rating: Int, title: String?, body: String): AppResult<ir.iraniyaragh.core.model.OwnReview> {
        val failure = validateReview(rating, title, body)
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = {
                api.create(
                    slug = slug,
                    idempotencyKey = Phase5Keys.stable("review-create", slug, "$rating|$title|$body"),
                    body = ReviewRequestDto(rating, title, body),
                )
            },
            transform = { it.toView() },
        )
    }

    override suspend fun update(
        id: String,
        expectedVersion: Int,
        rating: Int,
        title: String?,
        body: String,
    ): AppResult<ir.iraniyaragh.core.model.OwnReview> {
        val failure = validateReview(rating, title, body)
            ?: if (expectedVersion < 1) invalid("INVALID_REQUEST", "Expected version must be positive") else null
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = {
                api.update(
                    id = id,
                    idempotencyKey = Phase5Keys.stable("review-update", id, "$expectedVersion|$rating|$title|$body"),
                    body = ReviewUpdateRequestDto(expectedVersion, rating, title, body),
                )
            },
            transform = { it.toView() },
        )
    }

    private fun validateReview(rating: Int, title: String?, body: String): AppResult.Failure? = when {
        rating !in 1..5 -> invalid("VALIDATION_ERROR", "Rating must be between 1 and 5")
        title != null && title.length > 100 -> invalid("VALIDATION_ERROR", "Review title is too long")
        body.length !in 10..2000 -> invalid("VALIDATION_ERROR", "Review body must be 10 to 2000 characters")
        else -> null
    }
}

class SupportRepositoryImpl(
    private val api: SupportApi,
    private val json: Json,
) : SupportRepository {
    override suspend fun config(): AppResult<SupportConfig> {
        val contacts = executeEnvelope(
            json = json,
            call = { api.contacts() },
            transform = { it.toLinks() },
        )
        if (contacts is AppResult.Failure) return contacts
        val helper = executeEnvelope(
            json = json,
            call = { api.helper() },
            transform = { it.enabled },
        ).getOrNull() ?: false
        val returns = executeEnvelope(
            json = json,
            call = { api.returnsConfig() },
            transform = { it.enabled },
        ).getOrNull() ?: false
        return AppResult.Success(
            SupportConfig(
                links = (contacts as AppResult.Success).data,
                helperEnabled = helper,
                returnsEnabled = returns,
            ),
        )
    }
}

class DoorRepositoryImpl(
    private val api: DoorApi,
    private val json: Json,
) : DoorRepository {
    override suspend fun visibility() = executeEnvelope(
        json = json,
        call = { api.visibility() },
        transform = { it.enabled },
    )

    override suspend fun catalog() = executeEnvelope(
        json = json,
        call = { api.catalog() },
        transform = { it.toView() },
    )

    override suspend fun preview(items: List<DoorItem>): AppResult<ir.iraniyaragh.core.model.DoorQuotePreview> {
        val failure = validateItems(items)
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = { api.preview(doorRequest(items)) },
            transform = { it.quote.toView() },
        )
    }

    override suspend fun list(offset: Int, limit: Int) = executeEnvelope(
        json = json,
        call = { api.list(offset.coerceIn(0, 50_000), limit.coerceIn(1, 100)) },
        transform = { data -> data.items.map { it.toView() } },
    )

    override suspend fun detail(id: String) = commandEnvelope(
        call = { api.detail(id) },
    )

    override suspend fun create(items: List<DoorItem>) = createCommand("door-create", items) { key, body ->
        api.create(key, body)
    }

    override suspend fun createDraft(items: List<DoorItem>) = createCommand("door-draft-create", items) { key, body ->
        api.createDraft(key, body)
    }

    override suspend fun editDraft(
        id: String,
        expectedVersion: Int,
        items: List<DoorItem>,
    ): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> {
        val failure = versionInvalid(expectedVersion) ?: validateItems(items)
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = {
                api.editDraft(
                    id = id,
                    idempotencyKey = Phase5Keys.stable("door-draft-edit", id, "$expectedVersion|${itemsFingerprint(items)}"),
                    body = ir.iraniyaragh.core.network.dto.DoorDraftRequestDto(
                        items = items.map { it.toDto() },
                        expectedVersion = expectedVersion,
                    ),
                )
            },
            transform = { it.order.toView() },
        )
    }

    override suspend fun submit(id: String, expectedVersion: Int): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> =
        versionCommand("door-submit", id, expectedVersion) { key, body -> api.submit(id, key, body) }

    override suspend fun accept(id: String, expectedVersion: Int): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> =
        versionCommand("door-accept", id, expectedVersion) { key, body -> api.accept(id, key, body) }

    override suspend fun cancel(
        id: String,
        expectedVersion: Int,
        reason: String,
    ): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> {
        val failure = versionInvalid(expectedVersion)
            ?: if (reason.isBlank() || reason.length > 1000) invalid("VALIDATION_ERROR", "Reason is required") else null
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = {
                api.cancel(
                    id = id,
                    idempotencyKey = Phase5Keys.stable("door-cancel", id, "$expectedVersion|$reason"),
                    body = ir.iraniyaragh.core.network.dto.DoorTransitionRequestDto(
                        expectedVersion = expectedVersion,
                        status = "CANCELLED",
                        reason = reason,
                    ),
                )
            },
            transform = { it.order.toView() },
        )
    }

    override suspend fun message(id: String, message: String): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> {
        if (message.isBlank() || message.length > 1000) {
            return invalid("VALIDATION_ERROR", "Message must be 1 to 1000 characters")
        }
        return executeEnvelope(
            json = json,
            call = {
                api.message(
                    id = id,
                    idempotencyKey = Phase5Keys.stable("door-message", id, message),
                    body = ir.iraniyaragh.core.network.dto.DoorMessageRequestDto(message),
                )
            },
            transform = { it.order.toView() },
        )
    }

    override suspend fun uploadAttachment(
        id: String,
        fileName: String,
        mime: String,
        bytes: ByteArray,
    ): AppResult<ir.iraniyaragh.core.model.DoorAttachment> {
        if (!DoorAttachmentPolicy.isValidId(id) || bytes.size !in 1..DoorAttachmentPolicy.maxBytes) {
            return invalid("VALIDATION_ERROR", "Attachment or order identifier is invalid")
        }
        val safeName = sanitizeFileName(fileName)
        if (safeName.isBlank()) return invalid("VALIDATION_ERROR", "File name is required")
        val safeMime = DoorAttachmentPolicy.mimeType(mime)
            ?: return invalid("DOOR_ATTACHMENT_TYPE", "Unsupported attachment type")
        val body = bytes.toRequestBody(safeMime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", safeName, body)
        return executeEnvelope(
            json = json,
            call = { api.uploadFile(id, part) },
            transform = { response ->
                response.attachment.toView().takeIf { file ->
                    DoorAttachmentPolicy.isValidId(file.id) && file.filename.isNotBlank() &&
                        DoorAttachmentPolicy.mimeType(file.mime) != null && file.bytes == bytes.size
                }
            },
        )
    }

    override suspend fun downloadAttachment(
        id: String,
        fileId: String,
        fallbackName: String,
    ): AppResult<ir.iraniyaragh.core.model.DoorAttachmentDownload> {
        if (!DoorAttachmentPolicy.isValidId(id) || !DoorAttachmentPolicy.isValidId(fileId)) {
            return invalid("VALIDATION_ERROR", "Attachment or order identifier is invalid")
        }
        return try {
            val response = api.downloadFile(id, fileId)
            if (!response.isSuccessful) return AppResult.Failure(ApiErrors.from(response, json))
            val body = response.body() ?: return invalid("CONTRACT_VIOLATION", "Missing attachment body")
            body.use { payload ->
                val mime = DoorAttachmentPolicy.mimeType(payload.contentType()?.toString())
                    ?: return invalid("DOOR_ATTACHMENT_TYPE", "Unsupported attachment type")
                val declared = payload.contentLength()
                if (declared == 0L || declared > DoorAttachmentPolicy.maxBytes) {
                    return invalid("DOOR_ATTACHMENT_SIZE", "Attachment size is outside the allowed limit")
                }
                val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoorAttachmentPolicy.readBytes(payload.byteStream())
                } ?: return invalid("DOOR_ATTACHMENT_SIZE", "Attachment size is outside the allowed limit")
                if (declared >= 0L && declared != bytes.size.toLong()) {
                    return invalid("CONTRACT_VIOLATION", "Attachment length does not match the response")
                }
                val disposition = response.headers()["Content-Disposition"].orEmpty()
                val utf8Name = UTF8_FILENAME.find(disposition)?.groupValues?.getOrNull(1)?.let(::decodeUtf8FileName)
                val plainName = CONTENT_DISPOSITION_FILENAME.find(disposition)?.groupValues?.getOrNull(1)
                val name = sequenceOf(utf8Name, plainName, fallbackName).filterNotNull()
                    .map(::sanitizeFileName).firstOrNull { it.isNotBlank() } ?: "door-attachment"
                AppResult.Success(
                    ir.iraniyaragh.core.model.DoorAttachmentDownload(id, fileId, name, mime, bytes, bytes.size),
                )
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            AppResult.Failure(ApiErrors.from(error))
        }
    }

    override suspend fun initiatePayment(id: String): AppResult<PaymentInitiation> = executeEnvelope(
        json = json,
        call = { api.initiatePayment(id, Phase5Keys.stable("door-payment", id, "request")) },
        transform = { data -> data.toDomainOrNull() ?: throw IllegalStateException("Payment contract violation") },
    )

    private suspend fun createCommand(
        kind: String,
        items: List<DoorItem>,
        call: suspend (String, ir.iraniyaragh.core.network.dto.DoorOrderRequestDto) -> retrofit2.Response<ir.iraniyaragh.core.network.dto.ApiEnvelope<ir.iraniyaragh.core.network.dto.DoorOrderDataDto>>,
    ): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> {
        val failure = validateItems(items)
        if (failure != null) return failure
        val body = doorRequest(items)
        return executeEnvelope(
            json = json,
            call = { call(Phase5Keys.stable(kind, "customer", itemsFingerprint(items)), body) },
            transform = { it.order.toView() },
        )
    }

    private suspend fun versionCommand(
        kind: String,
        id: String,
        expectedVersion: Int,
        call: suspend (String, ir.iraniyaragh.core.network.dto.DoorVersionRequestDto) -> retrofit2.Response<ir.iraniyaragh.core.network.dto.ApiEnvelope<ir.iraniyaragh.core.network.dto.DoorOrderDataDto>>,
    ): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> {
        val failure = versionInvalid(expectedVersion)
        if (failure != null) return failure
        return executeEnvelope(
            json = json,
            call = { call(Phase5Keys.stable(kind, id, expectedVersion.toString()), ir.iraniyaragh.core.network.dto.DoorVersionRequestDto(expectedVersion)) },
            transform = { it.order.toView() },
        )
    }

    private suspend fun commandEnvelope(
        call: suspend () -> retrofit2.Response<ir.iraniyaragh.core.network.dto.ApiEnvelope<ir.iraniyaragh.core.network.dto.DoorOrderDataDto>>,
    ): AppResult<ir.iraniyaragh.core.model.DoorOrderDetail> = executeEnvelope(
        json = json,
        call = call,
        transform = { it.order.toView() },
    )

    private fun doorRequest(items: List<DoorItem>) = ir.iraniyaragh.core.network.dto.DoorOrderRequestDto(
        items = items.map { it.toDto() },
    )

    private fun itemsFingerprint(items: List<DoorItem>): String = buildString {
        items.forEach {
            append(it.modelId).append('|').append(it.widthMm).append('|').append(it.heightMm)
                .append('|').append(it.quantity).append('|').append(it.notes)
            it.selections.forEach { selection -> append('|').append(selection.slot).append(':').append(selection.materialId) }
            it.manufacturing?.let { manufacturing ->
                append('|').append(manufacturing.profileColor).append(':').append(manufacturing.handleModel)
                    .append(':').append(manufacturing.handleSide).append(':').append(manufacturing.hingeSide)
                    .append(':').append(manufacturing.drillingMode)
                manufacturing.holes.forEach { hole -> append(':').append(hole.distanceMm).append('@').append(hole.reference) }
            }
            append(';')
        }
    }

    private fun versionInvalid(expectedVersion: Int): AppResult.Failure? =
        if (expectedVersion < 1) invalid("INVALID_REQUEST", "Expected version must be positive") else null

    private fun validateItems(items: List<DoorItem>): AppResult.Failure? = when {
        items.isEmpty() || items.size > 50 -> invalid("VALIDATION_ERROR", "Door orders need 1 to 50 lines")
        items.any { it.widthMm < 1 || it.heightMm < 1 } -> invalid("VALIDATION_ERROR", "Dimensions must be positive")
        items.any { it.quantity !in 1..1000 } -> invalid("VALIDATION_ERROR", "Quantity must be 1 to 1000")
        items.any { it.selections.size > 30 } -> invalid("VALIDATION_ERROR", "Too many material selections")
        items.any { it.notes.length > 1000 } -> invalid("VALIDATION_ERROR", "Notes are too long")
        else -> null
    }
}

private fun invalid(code: String, message: String): AppResult.Failure = AppResult.Failure(
    AppError(kind = AppErrorKind.VALIDATION, code = code, message = message),
)
