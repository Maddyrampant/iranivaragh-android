package ir.iraniyaragh.core.database

import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import java.util.UUID
import javax.inject.Inject

class RoomIdempotencyStore @Inject constructor(
    private val dao: PendingOperationDao,
) : IdempotencyStore {
    override suspend fun reserve(
        kind: String,
        scope: String,
        fingerprint: String,
        payload: String,
    ): IdempotencyOperation {
        dao.pending(kind, scope)?.let { return it.toDomain() }
        val now = System.currentTimeMillis()
        val entity = PendingOperationEntity(
            key = UUID.randomUUID().toString(),
            kind = kind,
            scope = scope,
            fingerprint = fingerprint,
            state = IdempotencyOperationState.PENDING.name,
            attempts = 0,
            createdAt = now,
            updatedAt = now,
            lastError = null,
            payload = payload,
        )
        dao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun markSucceeded(key: String) {
        val current = dao.pendingByKey(key) ?: return
        dao.upsert(
            current.copy(
                state = IdempotencyOperationState.SUCCEEDED.name,
                updatedAt = System.currentTimeMillis(),
                lastError = null,
            ),
        )
    }

    override suspend fun markFailed(key: String, error: String) {
        val current = dao.pendingByKey(key) ?: return
        dao.upsert(
            current.copy(
                state = IdempotencyOperationState.FAILED.name,
                updatedAt = System.currentTimeMillis(),
                lastError = error.take(512),
            ),
        )
    }

    override suspend fun recordAttempt(key: String) {
        val current = dao.pendingByKey(key) ?: return
        dao.upsert(current.copy(attempts = current.attempts + 1, updatedAt = System.currentTimeMillis()))
    }

    override suspend fun recoverable(): List<IdempotencyOperation> = dao.recoverable().map { it.toDomain() }

    override suspend fun find(kind: String, scope: String): IdempotencyOperation? = dao.latest(kind, scope)?.toDomain()

    override suspend fun updatePayload(key: String, payload: String) {
        val current = dao.pendingByKey(key) ?: return
        dao.upsert(current.copy(payload = payload, updatedAt = System.currentTimeMillis()))
    }

    private fun PendingOperationEntity.toDomain() = IdempotencyOperation(
        key = key,
        kind = kind,
        scope = scope,
        fingerprint = fingerprint,
        state = IdempotencyOperationState.valueOf(state),
        attempts = attempts,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastError = lastError,
        payload = payload,
    )
}
