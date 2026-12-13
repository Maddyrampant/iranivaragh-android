package ir.iraniyaragh.app

import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.StockStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigInteger

class ComparisonPurchaseTest {
    @Test
    fun onlyAConfirmedPurchasableSingleActiveSkuCanBeAddedDirectly() {
        assertEquals(
            ComparisonPurchaseChoice.Direct("size-8"),
            comparisonPurchaseChoice(listOf(variant("size-8"), variant("old", active = false))),
        )
        assertEquals(
            ComparisonPurchaseChoice.Direct("low"),
            comparisonPurchaseChoice(listOf(variant("low", stock = StockStatus.LOW_STOCK))),
        )
    }

    @Test
    fun multipleActiveVariantsAlwaysRequireAChoiceEvenIfOnlyOneIsAvailable() {
        assertEquals(
            ComparisonPurchaseChoice.Choose,
            comparisonPurchaseChoice(listOf(variant("small"), variant("large", stock = StockStatus.OUT_OF_STOCK))),
        )
    }

    @Test
    fun noSkuIsGuessedForUnknownUnavailableInactiveOrMissingIds() {
        for (variants in listOf(
            emptyList(), listOf(variant("unknown", stock = StockStatus.UNKNOWN)),
            listOf(variant("sold", stock = StockStatus.OUT_OF_STOCK)),
            listOf(variant("off", active = false)), listOf(variant("")),
        )) {
            assertEquals(ComparisonPurchaseChoice.Unavailable, comparisonPurchaseChoice(variants))
        }
    }

    private fun variant(id: String, stock: StockStatus = StockStatus.IN_STOCK, active: Boolean = true) =
        ProductVariant(id, id, null, Money(BigInteger.ONE), active, stock, emptyList(), null, null, null)
}
