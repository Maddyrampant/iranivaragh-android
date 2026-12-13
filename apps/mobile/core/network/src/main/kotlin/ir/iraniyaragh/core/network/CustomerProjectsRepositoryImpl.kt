package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartView
import ir.iraniyaragh.core.model.CustomerProject
import ir.iraniyaragh.core.model.CustomerProjectItem
import ir.iraniyaragh.core.model.CustomerProjectsRepository
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.CartDataDto
import java.security.MessageDigest
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface CustomerProjectsApi {
    @GET("customers/me/projects")
    @Headers("Cache-Control: no-store")
    suspend fun projects(): Response<ApiEnvelope<CustomerProjectsDto>>

    @POST("customers/me/projects")
    @Headers("Cache-Control: no-store")
    suspend fun save(
        @Header("Idempotency-Key") key: String, @Body body: SaveCustomerProjectDto,
    ): Response<ApiEnvelope<CustomerProjectEnvelopeDto>>

    @POST("customers/me/projects/{id}/cart")
    @Headers("Cache-Control: no-store")
    suspend fun addToCart(
        @Path("id") id: String, @Header("Idempotency-Key") key: String, @Body body: ProjectVersionDto,
    ): Response<ApiEnvelope<CartDataDto>>
}

@Serializable data class CustomerProjectsDto(val projects: List<CustomerProjectDto>)
@Serializable data class CustomerProjectEnvelopeDto(val project: CustomerProjectDto)
@Serializable data class CustomerProjectDto(
    val id: String, val title: String, val version: Int, val updatedAt: String, val items: List<CustomerProjectItemDto>,
)
@Serializable data class CustomerProjectItemDto(
    val variantId: String, val quantity: Int, val sku: String, val title: String, val productSlug: String?,
)
@Serializable data class SaveCustomerProjectDto(val title: String, val cartVersion: Int)
@Serializable data class ProjectVersionDto(val expectedVersion: Int)

internal const val PROJECT_SAVE_KIND = "PROJECT_SAVE"
internal const val PROJECT_CART_KIND = "PROJECT_CART"
private val projectId = Regex("[A-Za-z0-9_-]{1,191}")

class CustomerProjectsRepositoryImpl @Inject constructor(
    private val api: CustomerProjectsApi,
    private val json: Json,
    private val sessions: SessionManager,
    private val operations: IdempotencyStore,
    private val cart: CartRepositoryImpl,
) : CustomerProjectsRepository {
    private val writes = Mutex()

    override suspend fun projects(): AppResult<List<CustomerProject>> {
        val session = sessions.sessionState.value ?: return signedOut()
        val result = executeEnvelope(json, { api.projects() }) { it.toDomainOrNull() }
        return if (sessions.sessionState.value == session) result else signedOut()
    }

    override suspend fun saveCart(title: String, cartVersion: Int): AppResult<CustomerProject> {
        val cleanTitle = checkedProjectTitle(title) ?: return invalid()
        if (cartVersion < 0) return invalid()
        val input = SaveCustomerProjectDto(cleanTitle, cartVersion)
        val fingerprint = digest("$cartVersion:$cleanTitle")
        return confirmedWrite(PROJECT_SAVE_KIND, fingerprint, 50L * 60L * 1_000L) { key, _ ->
            executeEnvelope(json, { api.save(key, input) }) {
                it.project.toDomainOrNull()?.takeIf { project -> project.title == cleanTitle && project.items.isNotEmpty() }
            }
        }
    }

    override suspend fun addToCart(id: String, expectedVersion: Int): AppResult<CartView> {
        if (!projectId.matches(id) || expectedVersion < 1) return invalid()
        return confirmedWrite(PROJECT_CART_KIND, "$id:$expectedVersion", 23L * 60L * 60L * 1_000L) { key, identity ->
            executeEnvelope(json, { api.addToCart(id, key, ProjectVersionDto(expectedVersion)) }) { payload ->
                payload.cart.toDomainOrNull()?.takeIf { !it.id.isNullOrBlank() && it.lines.isNotEmpty() && it.lines.size == payload.cart.lines.size }
            }.also { result ->
                if (result is AppResult.Success) cart.adoptAccountCart(identity, result.data)
            }
        }
    }

    private suspend fun <T> confirmedWrite(
        kind: String,
        fingerprint: String,
        maxReplayMs: Long,
        post: suspend (String, SessionIdentity) -> AppResult<T>,
    ): AppResult<T> {
        val session = sessions.sessionState.value ?: return signedOut()
        return writes.withLock {
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val operation = operations.reserve(kind, "user:${session.userId}:$fingerprint", fingerprint, "{}")
            val elapsed = System.currentTimeMillis() - operation.createdAt
            if (operation.attempts > 0 && (elapsed < 0L || elapsed >= maxReplayMs)) {
                return@withLock AppResult.Failure(AppError(AppErrorKind.CONFLICT, code = "PROJECT_REVIEW_STATE"))
            }
            operations.recordAttempt(operation.key)
            if (sessions.sessionState.value != session) return@withLock signedOut()
            val result = post(operation.key, session)
            when (result) {
                is AppResult.Success -> operations.markSucceeded(operation.key)
                is AppResult.Failure -> {
                    if (!result.error.isUncertain() && result.error.kind !in setOf(AppErrorKind.UNAUTHORIZED, AppErrorKind.RATE_LIMITED)) {
                        operations.markFailed(operation.key, result.error.asLabel())
                    }
                }
            }
            if (sessions.sessionState.value == session) result else signedOut()
        }
    }

    private fun invalid() = AppResult.Failure(AppError(AppErrorKind.VALIDATION, code = "INVALID_PROJECT_INPUT"))
    private fun signedOut() = AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED, code = "CUSTOMER_ACCOUNT_REQUIRED"))
}

private fun digest(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray())
    .joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 0xff) }

internal fun checkedProjectTitle(input: String): String? =
    input.trim().takeIf { it.length in 1..100 && it.none(Char::isISOControl) }

internal fun CustomerProjectsDto.toDomainOrNull(): List<CustomerProject>? {
    if (projects.size > 25 || projects.map { it.id }.distinct().size != projects.size) return null
    return projects.map { it.toDomainOrNull() ?: return null }
}

internal fun CustomerProjectDto.toDomainOrNull(): CustomerProject? {
    if (!projectId.matches(id) || version < 1 || checkedProjectTitle(title) == null ||
        items.size > 100 || items.map { it.variantId }.distinct().size != items.size
    ) return null
    val date = runCatching { Instant.parse(updatedAt) }.getOrNull() ?: return null
    val entries = items.map {
        if (!projectId.matches(it.variantId) || it.quantity !in 1..999_999 || it.sku.isBlank() || it.title.isBlank()) return null
        CustomerProjectItem(it.variantId, it.quantity, it.sku, it.title, it.productSlug?.takeIf(String::isNotBlank))
    }
    return CustomerProject(id, title, version, date, entries)
}
