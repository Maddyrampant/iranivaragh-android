package ir.iraniyaragh.feature.account

import org.junit.Assert.*
import org.junit.Test

class TradeQuickQuantityTest {
    @Test fun acceptsPersianArabicAndLatinIntegerQuantitiesWithinBounds() {
        assertEquals(235, tradeQuantity("۲٣5"))
        assertEquals(999999, tradeQuantity("۹۹۹۹۹۹"))
        assertNull(tradeQuantity("0"))
        assertNull(tradeQuantity("۱۰۰۰۰۰۰"))
        assertNull(tradeQuantity("۱٫۵"))
        assertNull(tradeQuantity("-۲"))
    }
}
