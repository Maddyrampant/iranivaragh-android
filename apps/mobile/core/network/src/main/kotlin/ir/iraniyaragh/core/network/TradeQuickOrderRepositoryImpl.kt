package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.TradeQuickLine
import ir.iraniyaragh.core.model.TradeQuickOrderRepository
import ir.iraniyaragh.core.model.TradeQuickPreview
import ir.iraniyaragh.core.model.TradeQuickPricedLine
import ir.iraniyaragh.core.model.TradeQuickStatus
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.CartDataDto
import ir.iraniyaragh.core.network.dto.MoneyDto
import java.text.Normalizer
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

interface TradeQuickOrderApi {
    @POST("cart/trade-quick-order/preview")
    @Headers("Cache-Control: no-store")
    suspend fun preview(@Body input: TradeQuickInputDto): Response<ApiEnvelope<TradeQuickPreviewDto>>

    @POST("cart/trade-quick-order")
    @Headers("Cache-Control: no-store")
    suspend fun add(
        @Header("Idempotency-Key") key: String, @Body input: TradeQuickCommitDto,
    ): Response<ApiEnvelope<CartDataDto>>
}

@Serializable data class TradeQuickLineDto(val sku: String, val quantity: Int)
@Serializable data class TradeQuickInputDto(val lines: List<TradeQuickLineDto>)
@Serializable data class TradeQuickCommitDto(val lines: List<TradeQuickLineDto>, val previewKey: String)
@Serializable data class TradeQuickPricedLineDto(
    val sku: String, val quantity: Int, val status: String, val available: Int?,
    val unitPrice: MoneyDto?, val projectedLineTotal: MoneyDto?,
)
@Serializable data class TradeQuickPreviewDto(
    val lines: List<TradeQuickPricedLineDto>,
    val previewKey: String?,
    val itemSubtotal: MoneyDto?,
    val cartPayable: MoneyDto?,
)

internal const val TRADE_QUICK_ADD_KIND = "TRADE_QUICK_ADD"
private val previewKeyPattern = Regex("[a-f0-9]{64}")
private val skuSpaces = Regex("[\\p{Z}\\s\\uFEFF]+")
private val latinLowercase = Regex("[a-z]")

class TradeQuickOrderRepositoryImpl @Inject constructor(
    private val api: TradeQuickOrderApi,
    private val json: Json,
    private val sessions: SessionManager,
    private val operations: IdempotencyStore,
    private val cart: CartRepositoryImpl,
) : TradeQuickOrderRepository {
    private val mutationLock = Mutex()

    override suspend fun preview(lines: List<TradeQuickLine>): AppResult<TradeQuickPreview> {
        val session = sessions.sessionState.value ?: return signedOut()
        val normal = normalizeTradeQuickLines(lines) ?: return invalid()
        val body = TradeQuickInputDto(normal.map { TradeQuickLineDto(it.sku, it.quantity) })
        val result = executeEnvelope(json, { api.preview(body) }) { it.toDomainOrNull(normal) }
        return if (sessions.sessionState.value == session) result else signedOut()
    }

    override suspend fun add(preview: TradeQuickPreview): AppResult<CartView> {
        val session = sessions.sessionState.value ?: return signedOut()
        val normal = normalizeTradeQuickLines(preview.requested) ?: return invalid()
        val key = preview.previewKey?.takeIf(previewKeyPattern::matches) ?: return invalid()
        if (!preview.canAdd || preview.lines.map { TradeQuickLine(canonicalSku(it.sku), it.quantity) }.toSet() != normal.toSet()) {
            return invalid()
        }
        val payload = TradeQuickCommitDto(normal.map { TradeQuickLineDto(it.sku, it.quantity) }, key)
        // The server digest already binds all requested SKUs, totals, cart version and promotion data.
        return mutationLock.withLock {
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val command = operations.reserve(TRADE_QUICK_ADD_KIND, "user:${session.userId}", key, "{}")
            if (command.fingerprint != key || (command.attempts > 0 &&
                    !reorderReplayStillSafe(command.createdAt, System.currentTimeMillis()))
            ) return@withLock AppResult.Failure(AppError(AppErrorKind.CONFLICT, code = "TRADE_REVIEW_PENDING"))
            operations.recordAttempt(command.key)
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val result = executeEnvelope(json, { api.add(command.key, payload) }) { response ->
                response.cart.toDomainOrNull()?.takeIf {
                    !it.id.isNullOrBlank() && it.lines.isNotEmpty() && it.lines.size == response.cart.lines.size
                }
            }
            when (result) {
                is AppResult.Success -> {
                    operations.markSucceeded(command.key)
                    cart.adoptAccountCart(session, result.data)
                }
                is AppResult.Failure -> {
                    if (!result.error.isUncertain() && result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                        operations.markFailed(command.key, result.error.asLabel())
                    }
                }
            }
            if (sessions.sessionState.value == session) result else signedOut()
        }
    }

    private fun invalid() = AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_TRADE_QUICK_INPUT"))
    private fun signedOut() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
}

internal fun canonicalSku(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFC)
    .replace(skuSpaces, " ").trim().replace(latinLowercase) { it.value.uppercase(java.util.Locale.ROOT) }

internal fun normalizeTradeQuickLines(lines: List<TradeQuickLine>): List<TradeQuickLine>? {
    if (lines.size !in 1..100 || lines.any { it.sku.length !in 1..120 || it.sku.any(Char::isISOControl) || it.quantity !in 1..999_999 }) {
        return null
    }
    val normal = lines.map { it.copy(sku = canonicalSku(it.sku)) }.sortedBy { it.sku }
    if (normal.any { it.sku.isBlank() } || normal.map { it.sku }.distinct().size != normal.size) return null
    return normal
}

internal fun TradeQuickPreviewDto.toDomainOrNull(input: List<TradeQuickLine>): TradeQuickPreview? {
    if (lines.size != input.size || lines.map { TradeQuickLine(canonicalSku(it.sku), it.quantity) }.toSet() != input.toSet()) return null
    val quoteLines = lines.map { row ->
        val status = TradeQuickStatus.entries.firstOrNull { it.name == row.status } ?: return null
        if (row.available != null && row.available < 0) return null
        val unit = row.unitPrice?.let { it.toDomainOrNull() ?: return null }
        val total = row.projectedLineTotal?.let { it.toDomainOrNull() ?: return null }
        TradeQuickPricedLine(row.sku, row.quantity, status, row.available, unit, total)
    }
    val allReady = quoteLines.all { it.status == TradeQuickStatus.READY }
    val key = previewKey?.takeIf(previewKeyPattern::matches)
    val subtotal = itemSubtotal?.let { it.toDomainOrNull() ?: return null }
    val payable = cartPayable?.let { it.toDomainOrNull() ?: return null }
    if (allReady) {
        if (key == null || subtotal == null || payable == null || payable.amount > subtotal.amount ||
            quoteLines.any { (it.available ?: -1) < it.quantity || it.unitPrice == null || it.projectedLineTotal == null }
        ) return null
    } else if (previewKey != null || subtotal != null || payable != null || quoteLines.any { it.projectedLineTotal != null }) {
        return null
    }
    return TradeQuickPreview(input, quoteLines, key, subtotal, payable)
}
