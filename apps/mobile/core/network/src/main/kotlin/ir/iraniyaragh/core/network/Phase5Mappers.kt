package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.BlogImage
import ir.iraniyaragh.core.model.BlogPage
import ir.iraniyaragh.core.model.BlogPost
import ir.iraniyaragh.core.model.BlogPostSummary
import ir.iraniyaragh.core.model.BlogSource
import ir.iraniyaragh.core.model.ContactLink
import ir.iraniyaragh.core.model.CreditAccountView
import ir.iraniyaragh.core.model.CreditDocumentView
import ir.iraniyaragh.core.model.CreditReturnView
import ir.iraniyaragh.core.model.CreditStatementView
import ir.iraniyaragh.core.model.DoorAttachment
import ir.iraniyaragh.core.model.DoorCatalogView
import ir.iraniyaragh.core.model.DoorHole
import ir.iraniyaragh.core.model.DoorItem
import ir.iraniyaragh.core.model.DoorManufacturing
import ir.iraniyaragh.core.model.DoorMaterialView
import ir.iraniyaragh.core.model.DoorModelView
import ir.iraniyaragh.core.model.DoorOrderDetail
import ir.iraniyaragh.core.model.DoorPayment
import ir.iraniyaragh.core.model.DoorQuoteLine
import ir.iraniyaragh.core.model.DoorQuotePart
import ir.iraniyaragh.core.model.DoorQuotePreview
import ir.iraniyaragh.core.model.DoorRecord
import ir.iraniyaragh.core.model.DoorSelection
import ir.iraniyaragh.core.model.DoorTechnicalRange
import ir.iraniyaragh.core.model.InvoiceDetail
import ir.iraniyaragh.core.model.InvoiceLineView
import ir.iraniyaragh.core.model.InvoicePdfView
import ir.iraniyaragh.core.model.InvoiceSummary
import ir.iraniyaragh.core.model.NotificationItem
import ir.iraniyaragh.core.model.NotificationPage
import ir.iraniyaragh.core.model.OwnReview
import ir.iraniyaragh.core.model.PublicReview
import ir.iraniyaragh.core.model.ReviewEligibility
import ir.iraniyaragh.core.model.ReviewPage
import ir.iraniyaragh.core.model.ReviewSummary
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.network.dto.BlogImageDto
import ir.iraniyaragh.core.network.dto.BlogListDto
import ir.iraniyaragh.core.network.dto.BlogPostDto
import ir.iraniyaragh.core.network.dto.BlogPostResultDto
import ir.iraniyaragh.core.network.dto.BlogSourceDto
import ir.iraniyaragh.core.network.dto.BlogSummaryDto
import ir.iraniyaragh.core.network.dto.ContactsDto
import ir.iraniyaragh.core.network.dto.CreditAccountDto
import ir.iraniyaragh.core.network.dto.CreditDocumentDto
import ir.iraniyaragh.core.network.dto.CreditReturnDto
import ir.iraniyaragh.core.network.dto.CreditStatementDto
import ir.iraniyaragh.core.network.dto.DoorAdjustmentDto
import ir.iraniyaragh.core.network.dto.DoorCatalogDto
import ir.iraniyaragh.core.network.dto.DoorItemDto
import ir.iraniyaragh.core.network.dto.DoorManufacturingDto
import ir.iraniyaragh.core.network.dto.DoorMaterialDto
import ir.iraniyaragh.core.network.dto.DoorModelDto
import ir.iraniyaragh.core.network.dto.DoorAttachmentDto
import ir.iraniyaragh.core.network.dto.DoorOrderDto
import ir.iraniyaragh.core.network.dto.DoorQuoteSnapshotDto
import ir.iraniyaragh.core.network.dto.DoorSelectionDto
import ir.iraniyaragh.core.network.dto.InvoiceDto
import ir.iraniyaragh.core.network.dto.InvoiceLineDto
import ir.iraniyaragh.core.network.dto.InvoiceListDto
import ir.iraniyaragh.core.network.dto.InvoicePdfDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import ir.iraniyaragh.core.network.dto.NotificationItemDto
import ir.iraniyaragh.core.network.dto.NotificationListDto
import ir.iraniyaragh.core.network.dto.OwnReviewDto
import ir.iraniyaragh.core.network.dto.ReviewEligibilityDto
import ir.iraniyaragh.core.network.dto.ReviewPageDto
import ir.iraniyaragh.core.network.dto.ReviewSummaryDto

internal fun NotificationListDto.toPage() = NotificationPage(
    items = items.map { it.toItem() },
    unreadCount = unreadCount,
    nextCursor = nextCursor,
)

internal fun NotificationItemDto.toItem() = NotificationItem(
    id = id,
    kind = kind,
    title = title,
    body = body,
    href = href,
    read = read,
    createdAt = createdAt,
)

internal fun CreditStatementDto.toView() = CreditStatementView(
    account = account?.toView(),
    documents = documents.map { it.toView() },
    total = total,
    offset = offset,
    limit = limit,
)

internal fun CreditAccountDto.toView() = CreditAccountView(
    id = id,
    status = status,
    creditLimit = creditLimit.amount,
    termsDays = termsDays,
    outstanding = outstanding.amount,
    availableCredit = availableCredit.amount,
    overdue = overdue.amount,
    overLimit = overLimit,
)

internal fun CreditDocumentDto.toView() = CreditDocumentView(
    id = id,
    kind = kind,
    orderId = orderId,
    originalAmount = originalAmount.amount,
    effectivePrincipal = effectivePrincipal.amount,
    outstanding = outstanding.amount,
    status = status,
    issuedAt = issuedAt,
    dueAt = dueAt,
)

internal fun CreditReturnDto.toView() = CreditReturnView(
    id = id,
    orderId = orderId,
    kind = kind,
    amount = amount.amount,
    debtCredit = debtCredit.amount,
    refundDue = refundDue.amount,
    refunded = refunded.amount,
    refundRemaining = refundRemaining.amount,
)

internal fun InvoiceListDto.toSummaries(): List<InvoiceSummary> = items.map {
    InvoiceSummary(
        id = it.id,
        number = it.number,
        orderId = it.orderId,
        issuedAt = it.issuedAt,
        total = it.total.amount,
    )
}

internal fun InvoiceDto.toDetail() = InvoiceDetail(
    id = id,
    number = number,
    orderId = orderId,
    issuedAt = issuedAt,
    sellerName = seller.name,
    sellerAddress = seller.address,
    buyerLabel = buyerLabel,
    address = listOf(address.provinceCode, address.city, address.address, address.postalCode)
        .filter(String::isNotBlank)
        .joinToString("، "),
    shippingTitle = shippingTitle,
    taxTreatment = taxPolicy.treatment,
    subtotal = quote.subtotal.amount,
    discount = quote.discount.amount,
    shipping = quote.shipping.amount,
    netAmount = quote.netAmount.amount,
    tax = quote.tax.amount,
    total = quote.total.amount,
    lines = lines.map { it.toView() },
)

internal fun InvoiceLineDto.toView() = InvoiceLineView(
    sku = sku,
    title = title,
    quantity = quantity,
    unitPrice = unitPrice.amount,
    discount = discount.amount,
    netAmount = netAmount.amount,
    tax = tax.amount,
    total = total.amount,
)

internal fun InvoicePdfDto.toView() = InvoicePdfView(
    documentId = documentId,
    status = status,
    sha256 = sha256,
    byteCount = byteCount,
    replayed = replayed,
)

internal fun BlogListDto.toPage() = BlogPage(
    items = items.map { it.toSummary() },
    page = meta.page,
    pages = meta.pages,
    total = meta.total,
)

internal fun BlogSummaryDto.toSummary() = BlogPostSummary(
    slug = slug,
    title = title,
    excerpt = excerpt,
    cover = cover?.toView(),
    tags = tags,
    publishedAt = publishedAt,
    readingMinutes = readingMinutes,
)

internal fun BlogImageDto.toView() = BlogImage(url, width, height, alt)

internal fun BlogPostDto.toSummary() = BlogPostSummary(
    slug = slug,
    title = title,
    excerpt = excerpt,
    cover = cover?.toView(),
    tags = tags,
    publishedAt = publishedAt,
    readingMinutes = readingMinutes,
)

internal fun BlogPostResultDto.toPost() = BlogPost(
    post = post?.toSummary() ?: BlogPostSummary(
        slug = redirectSlug.orEmpty(),
        title = "",
        excerpt = "",
        cover = null,
        tags = emptyList(),
        publishedAt = "",
        readingMinutes = 0,
    ),
    bodyHtml = post?.bodyHtml.orEmpty(),
    sources = post?.sources?.map { it.toView() }.orEmpty(),
    redirectSlug = redirectSlug,
)

internal fun BlogSourceDto.toView() = BlogSource(title, url, accessedAt)

internal fun ReviewSummaryDto.toView() = ReviewSummary(
    count = count,
    average = average,
    counts = counts.take(5),
)

internal fun ReviewPageDto.toView() = ReviewPage(
    summary = summary.toView(),
    items = items.map {
        PublicReview(
            id = it.id,
            rating = it.rating,
            title = it.title,
            body = it.body,
            authorName = it.authorName,
            publishedAt = it.publishedAt,
            staffReply = it.staffReply,
        )
    },
    page = meta.page,
    pages = meta.pages,
    total = meta.total,
)

internal fun OwnReviewDto.toView() = OwnReview(
    id = id,
    rating = rating,
    title = title,
    body = body,
    status = status,
    version = version,
    moderationNote = moderationNote,
)

internal fun ReviewEligibilityDto.toView() = ReviewEligibility(
    canReview = canReview,
    reason = reason,
    review = review?.toView(),
)

internal fun ContactsDto.toLinks(): List<ContactLink> = links.map {
    ContactLink(it.id, it.channel, it.label, it.value)
}

internal fun DoorCatalogDto.toView() = DoorCatalogView(
    models = models.map { it.toView() },
    materials = materials.map { it.toView() },
    floatingEnabled = floatingEnabled,
    settingsVersion = settingsVersion,
)

internal fun DoorModelDto.toView() = DoorModelView(
    id = id,
    code = code,
    title = title,
    type = type,
    imageUrl = imageUrl,
    technical = configuration.technical?.let {
        DoorTechnicalRange(it.minWidthMm, it.maxWidthMm, it.minHeightMm, it.maxHeightMm)
    },
    slots = configuration.slots.map { ir.iraniyaragh.core.model.DoorSlot(it.key, it.title, it.materialIds, it.required) },
)

internal fun DoorMaterialDto.toView() = DoorMaterialView(
    id = id,
    code = code,
    title = title,
    category = category,
    color = configuration.color,
    unit = configuration.unit,
    rate = configuration.rate,
    imageUrl = imageUrl,
)

internal fun DoorItemDto.toView() = DoorItem(
    modelId = modelId,
    widthMm = widthMm,
    heightMm = heightMm,
    quantity = quantity,
    selections = selections.map { it.toView() },
    manufacturing = manufacturing?.toView(),
    notes = notes,
)

internal fun DoorSelectionDto.toView() = DoorSelection(slot, materialId)

internal fun DoorManufacturingDto.toView() = DoorManufacturing(
    profileColor = profileColor,
    handleModel = handleModel,
    handleSide = handleSide,
    hingeSide = hingeSide,
    drillingMode = drillingMode,
    holes = holes.map { DoorHole(it.distanceMm, it.reference) },
)

internal fun DoorQuoteSnapshotDto.toView() = DoorQuotePreview(
    lines = lines.map {
        DoorQuoteLine(
            title = it.title,
            quantity = it.quantity,
            widthMm = it.widthMm,
            heightMm = it.heightMm,
            unitTotal = it.unitTotal,
            total = it.total,
            parts = it.parts.map { part -> DoorQuotePart(part.title, part.amount, part.materialId, part.unit) },
        )
    },
    reasons = reasons,
    calculatedTotal = calculatedTotal,
    total = total,
    adjustments = adjustments.map { it.title to it.amount },
    approvalReason = approvalReason,
)

internal fun DoorAttachmentDto.toView() = DoorAttachment(
    id = id,
    filename = filename,
    mime = mime,
    bytes = bytes,
)

internal fun DoorOrderDto.toView() = DoorOrderDetail(
    id = id,
    number = number,
    status = status,
    version = version,
    items = items.map { it.toView() },
    quoteTotal = quote.snapshot.total,
    quotes = quotes.map { it.version },
    paid = paid,
    remaining = remaining,
    financialStatus = financialStatus,
    payments = payments.map {
        DoorPayment(it.id, it.amount, it.refunded, it.status, it.quoteId, it.createdAt)
    },
    records = records.map { DoorRecord(it.id, it.action, it.message, it.createdAt) },
    attachments = attachments.map { it.toView() },
    acceptedQuoteVersion = customerAcceptedQuoteVersion,
)

internal fun DoorItem.toDto() = DoorItemDto(
    modelId = modelId,
    widthMm = widthMm,
    heightMm = heightMm,
    quantity = quantity,
    selections = selections.map { DoorSelectionDto(it.slot, it.materialId) },
    manufacturing = manufacturing?.let {
        DoorManufacturingDto(
            profileColor = it.profileColor,
            handleModel = it.handleModel,
            handleSide = it.handleSide,
            hingeSide = it.hingeSide,
            drillingMode = it.drillingMode,
            holes = it.holes.map { hole -> ir.iraniyaragh.core.network.dto.DoorHoleDto(hole.distanceMm, hole.reference) },
        )
    },
    notes = notes,
)

internal fun MoneyDto?.amountOrZero(): String = this?.amount ?: "0"
