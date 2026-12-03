package ir.iraniyaragh.core.model

import ir.iraniyaragh.core.common.AppError

data class PaymentInitiation(
    val paymentId: String,
    val status: String,
    val provider: String,
    val amount: Money,
    val authority: String,
    val redirectUrl: String,
)

data class PaymentVerification(
    val paymentId: String,
    val status: String,
    val provider: String,
    val amount: Money,
    val authority: String,
    val referenceId: String?,
    val outcome: String,
    val orderId: String,
    val orderStatus: String,
    val consumedReservations: Int?,
    val fulfillmentId: String?,
)

sealed interface PaymentOutcome {
    data class Paid(val verification: PaymentVerification) : PaymentOutcome
    data class Replayed(val verification: PaymentVerification) : PaymentOutcome
    data class VerifiedAfterCancellation(val verification: PaymentVerification) : PaymentOutcome
    data class NotPaid(val verification: PaymentVerification) : PaymentOutcome
    data class Uncertain(
        val paymentId: String?,
        val authority: String,
        val orderId: String?,
        val error: AppError,
    ) : PaymentOutcome
}
