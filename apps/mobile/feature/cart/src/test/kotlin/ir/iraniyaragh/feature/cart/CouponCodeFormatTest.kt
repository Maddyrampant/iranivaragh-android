package ir.iraniyaragh.feature.cart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CouponCodeFormatTest {
    @Test fun acceptsLettersDigitsAndApprovedSeparatorsWithoutChangingServerInput() {
        assertEquals("فروش_۱۲-الف", formatCouponCode(" فروش_۱۲-الف "))
        assertEquals("Save 10", formatCouponCode("Save 10"))
        assertEquals("A".repeat(64), formatCouponCode("A".repeat(64)))
    }

    @Test fun rejectsBlankPunctuationOnlyAndOversizedCodesBeforeRemoteValidation() {
        listOf("", " -_ ", "x/y", "۱🙂", "A".repeat(65)).forEach {
            assertNull(formatCouponCode(it))
        }
    }
}
