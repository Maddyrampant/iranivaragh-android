package ir.iraniyaragh.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

class ProductComparisonTest {
    @Test fun `matches only within category and does not turn missing into a value`() {
        val row = technicalComparisonRows(listOf(
            product("1", "hinge", "8"), product("2", "hinge", null), product("3", "rail", "8"),
        ), false).first { it.categoryId == "hinge" }
        assertEquals(TechnicalComparisonCell.Values(listOf("8"), listOf("8")), row.cells[0])
        assertEquals(TechnicalComparisonCell.Missing, row.cells[1])
        assertEquals(TechnicalComparisonCell.NotComparable, row.cells[2])
    }

    @Test fun `only differences hides equal rows and keeps different codes`() {
        assertTrue(technicalComparisonRows(listOf(product("1", "hinge", "8"), product("2", "hinge", "8")), true).isEmpty())
        assertEquals(1, technicalComparisonRows(listOf(product("1", "hinge", "8"), product("2", "hinge", "9")), true).size)
    }

    private fun product(id: String, category: String, value: String?): ProductDetail {
        val attrs = value?.let { listOf(VariantAttribute("length", "طول", it, it, false)) }.orEmpty()
        return ProductDetail(
            ProductSummary(id, id, id, null, null, StockStatus.UNKNOWN, null, categoryId = category),
            null, null, null,
            listOf(ProductVariant(id, id, null, Money(BigInteger.ONE), true, StockStatus.UNKNOWN, attrs, null, null, null)),
            emptyList(),
        )
    }
}
