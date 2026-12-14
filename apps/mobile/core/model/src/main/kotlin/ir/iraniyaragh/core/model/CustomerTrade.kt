package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import java.time.Instant

enum class CustomerTradeStatus { PENDING, APPROVED, REJECTED, REVOKED }

data class CustomerTradeAccount(
    val businessName: String,
    val status: CustomerTradeStatus,
    val version: Int,
    val submittedAt: Instant,
    val reviewedAt: Instant?,
)

data class CustomerTradeView(val trade: CustomerTradeAccount?)

interface CustomerTradeRepository {
    suspend fun account(): AppResult<CustomerTradeView>
    suspend fun apply(businessName: String, expectedVersion: Int): AppResult<CustomerTradeAccount>
}
