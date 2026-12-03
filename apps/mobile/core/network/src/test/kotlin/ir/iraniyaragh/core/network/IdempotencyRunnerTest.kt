package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.IdempotencyOperation
import ir.iraniyaragh.core.model.IdempotencyOperationState
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.ReconciliationScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdempotencyRunnerTest {
    @Test
    fun `reuses pending key and records success`() = runTest {
        val store = FakeIdempotencyStore(
            pending = operation(key = "reused-key"),
        )
        val runner = IdempotencyRunner(store, FakeReconciliationScheduler())
        val usedKeys = mutableListOf<String>()
        val updated = mutableListOf<Pair<String, String>>()

        val result = runner.run(
            kind = "PAYMENT_INITIATE",
            scope = "user:1:order-1",
            fingerprint = "pay:order-1",
            payload = "{}",
            onSuccess = { key, value -> updated += key to value },
        ) { key ->
            usedKeys += key
            AppResult.Success("authority")
        }

        assertEquals("authority", (result as AppResult.Success).data)
        assertEquals(listOf("reused-key"), usedKeys)
        assertEquals(listOf("reused-key"), store.succeeded)
        assertEquals(listOf("reused-key" to "authority"), updated)
    }

    @Test
    fun `uncertain failure schedules reconciliation instead of marking failed`() = runTest {
        val store = FakeIdempotencyStore(pending = operation())
        val scheduler = FakeReconciliationScheduler()
        val runner = IdempotencyRunner(store, scheduler)

        val result = runner.run(
            kind = "PAYMENT_INITIATE",
            scope = "user:1:order-1",
            fingerprint = "pay:order-1",
            payload = "{}",
        ) { AppResult.Failure(AppError(AppErrorKind.TIMEOUT, code = "NETWORK_TIMEOUT")) }

        assertTrue(result is AppResult.Failure)
        assertEquals(1, scheduler.count)
        assertTrue(store.failed.isEmpty())
    }

    @Test
    fun `definite failure marks operation failed`() = runTest {
        val store = FakeIdempotencyStore(pending = operation())
        val scheduler = FakeReconciliationScheduler()
        val runner = IdempotencyRunner(store, scheduler)

        val result = runner.run(
            kind = "CHECKOUT_CREATE",
            scope = "user:1",
            fingerprint = "quote",
            payload = "{}",
        ) { AppResult.Failure(AppError(AppErrorKind.CONFLICT, code = "INSUFFICIENT_STOCK")) }

        assertTrue(result is AppResult.Failure)
        assertEquals(0, scheduler.count)
        assertEquals(listOf("failed-key" to "INSUFFICIENT_STOCK"), store.failed)
    }

    private fun operation(key: String = "failed-key") = IdempotencyOperation(
        key = key,
        kind = "PAYMENT_INITIATE",
        scope = "user:1:order-1",
        fingerprint = "pay:order-1",
        state = IdempotencyOperationState.PENDING,
        attempts = 0,
        createdAt = 0L,
        updatedAt = 0L,
        lastError = null,
        payload = "{}",
    )

    private class FakeIdempotencyStore(
        private val pending: IdempotencyOperation,
    ) : IdempotencyStore {
        val succeeded = mutableListOf<String>()
        val failed = mutableListOf<Pair<String, String>>()

        override suspend fun reserve(
            kind: String,
            scope: String,
            fingerprint: String,
            payload: String,
        ) = pending

        override suspend fun markSucceeded(key: String) {
            succeeded += key
        }

        override suspend fun markFailed(key: String, error: String) {
            failed += key to error
        }

        override suspend fun recordAttempt(key: String) = Unit

        override suspend fun recoverable() = emptyList<IdempotencyOperation>()

        override suspend fun find(kind: String, scope: String) = null

        override suspend fun updatePayload(key: String, payload: String) = Unit
    }

    private class FakeReconciliationScheduler : ReconciliationScheduler {
        var count = 0
            private set

        override fun enqueue() {
            count++
        }
    }
}
