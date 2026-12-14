package ir.iraniyaragh.app

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.ui.ProductCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigInteger

@RunWith(AndroidJUnit4::class)
class HomeQuickCartContractTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun addOnCardDoesNotOpenProductDetails() {
        var opens = 0
        var adds = 0
        compose.setContent {
            IraniyaraghTheme {
                ProductCard(product(), onClick = { opens++ }, onQuickCart = { adds++ })
            }
        }
        compose.onNodeWithText("افزودن به سبد").assert(hasClickAction()).performClick()
        compose.runOnIdle {
            assertEquals(1, adds)
            assertEquals(0, opens)
        }
        compose.onNodeWithText("دیدن محصول").assert(hasClickAction()).performClick()
        compose.runOnIdle {
            assertEquals(1, adds)
            assertEquals(1, opens)
        }
    }

    @Test
    fun variantChooserPassesExactOptionId() {
        val chosen = mutableListOf<String>()
        compose.setContent {
            IraniyaraghTheme {
                QuickCartVariantDialog(
                    options = QuickCartOptions(
                        product(),
                        listOf(variant("small-id", "مدل کوچک"), variant("large-id", "مدل بزرگ")),
                    ),
                    onChoose = { chosen += it },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("مدل بزرگ").assert(hasClickAction()).performClick()
        compose.runOnIdle { assertEquals(listOf("large-id"), chosen) }
    }

    private fun product() =
        ProductSummary("1", "یراق نمونه تست", "test-product", Money(BigInteger.valueOf(5000L)),
            null, StockStatus.IN_STOCK, null)

    private fun variant(id: String, title: String) =
        ProductVariant(id, id, title, Money(BigInteger.valueOf(5000L)), true,
            StockStatus.IN_STOCK, emptyList(), null, null, null)
}
