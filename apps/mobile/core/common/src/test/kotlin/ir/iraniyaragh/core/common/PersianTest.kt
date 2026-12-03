package ir.iraniyaragh.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigInteger

class PersianTest {
    @Test
    fun normalizesPersianAndArabicDigits() {
        assertEquals("09123456789", Persian.toLatinDigits("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("09123456789", Persian.toLatinDigits("٠٩١٢٣٤٥٦٧٨٩"))
        assertEquals("۱۲۳۴", Persian.toPersianDigits("1234"))
    }

    @Test
    fun formatsGroupedPersianNumbers() {
        assertEquals("۱۲٬۳۴۵", Persian.formatNumber(12_345L))
        assertEquals("۱۲۳٬۴۵۶", Persian.formatNumber(BigInteger("123456")))
    }

    @Test
    fun convertsMoneyExactWithoutFloatingPoint() {
        assertEquals("۱۲۳ تومان", MoneyFormatter.toman(BigInteger("1230")))
        assertEquals("۱۲۳٫۵ تومان", MoneyFormatter.toman(BigInteger("1235")))
        assertEquals("۹٬۲۲۳٬۳۷۲٬۰۳۶٬۸۵۴٬۷۷۵٬۸۰۷ تومان", MoneyFormatter.toman(BigInteger("92233720368547758070")))
    }

    @Test
    fun normalizesIranianMobileNumbers() {
        assertEquals("+989123456789", IranianMobile.normalize("09123456789"))
        assertEquals("+989123456789", IranianMobile.normalize("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("+989123456789", IranianMobile.normalize("989123456789"))
        assertEquals("+989123456789", IranianMobile.normalize("+98 912 345 6789"))
        assertNull(IranianMobile.normalize("12345"))
    }
}
