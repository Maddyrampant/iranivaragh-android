package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppResult
import java.math.BigInteger
import java.time.Instant

enum class LoyaltyEntryKind { PURCHASE, PURCHASE_REVERSAL, REFERRAL, REFERRAL_REVERSAL }

data class LoyaltyEntry(
    val id: String,
    val kind: LoyaltyEntryKind,
    val points: BigInteger,
    val createdAt: Instant,
)

data class LoyaltyAccount(
    val purchaseUnitIrr: BigInteger?,
    val referralFloorIrr: BigInteger?,
    val referralBonus: Int?,
    val balance: BigInteger,
    val inviteCode: String?,
    val referralRegistered: Boolean,
    val recent: List<LoyaltyEntry>,
)

interface LoyaltyRepository {
    suspend fun account(): AppResult<LoyaltyAccount>
    suspend fun createInvite(): AppResult<String>
    suspend fun registerReferral(code: String): AppResult<Unit>
}
