package ir.iraniyaragh.feature.orders

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderReorderEligibilityTest {
    @Test fun allowsOnlyCompletePastPurchasesRecognizedByTheWebsite() {
        listOf("PAID", "CREDIT_APPROVED", "RETURNED").forEach { state ->
            assertTrue(isCompleteRepeatPurchase(state, 2, 2))
        }
        listOf("PENDING_PAYMENT", "CANCELLED", "UNKNOWN").forEach { state ->
            assertFalse(isCompleteRepeatPurchase(state, 2, 2))
        }
    }

    @Test fun emptyOrTruncatedOrdersCannotBeRepeatedFromTheUi() {
        assertFalse(isCompleteRepeatPurchase("PAID", 0, 0))
        assertFalse(isCompleteRepeatPurchase("PAID", 1, 2))
        assertFalse(isCompleteRepeatPurchase("PAID", 101, 101))
        assertFalse(isEligibleForReorder(null))
    }
}
