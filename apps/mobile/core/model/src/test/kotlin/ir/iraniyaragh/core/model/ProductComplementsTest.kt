package ir.iraniyaragh.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductComplementsTest {
    @Test fun `keeps configured order and excludes unavailable results duplicate IDs and the current product`() {
        val result = orderedProductComplements(
            "self", listOf("two", "missing", "self", "one", "two"),
            listOf(product("one"), product("self"), product("two"), product("unrelated")),
        )
        assertEquals(listOf("two", "one"), result.map { it.id })
    }

    private fun product(id: String) = ProductSummary(id, id, id, null, null, StockStatus.UNKNOWN, null)
}
