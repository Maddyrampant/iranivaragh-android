package ir.iraniyaragh.feature.cart

import org.junit.Assert.*
import org.junit.Test

class CartQuantityInputTest {
    @Test fun exactPersianArabicAndLatinNumbersUseTheSameServerUnits() {
        assertEquals(230, parseCartQuantity("۲٣0", 230))
        assertEquals(3, parseCartQuantity(" ۰۳ ", 12))
        assertEquals(999999, parseCartQuantity("۹۹۹۹۹۹", Int.MAX_VALUE))
    }

    @Test fun invalidOrOutOfStockQuantityIsNeverSentToServer() {
        listOf("", "۰", "-۱", "۱٫۵", "۱٬۰۰۰", "۹۹۹۹۹۹۹", "۱۲").forEach { assertNull(parseCartQuantity(it, 11)) }
        assertNull(parseCartQuantity("۱", 0))
        assertNull(parseCartQuantity("۲", -1))
    }
}
