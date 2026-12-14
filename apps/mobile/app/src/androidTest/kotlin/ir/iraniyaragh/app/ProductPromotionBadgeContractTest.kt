package ir.iraniyaragh.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductCampaignScope
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.PublicProductCampaign
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.ui.LocalProductCampaigns
import ir.iraniyaragh.core.ui.ProductCard
import org.junit.Rule
import org.junit.Test

class ProductPromotionBadgeContractTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cardDisplaysExactServerLabelAndHidesItWhenProductLeavesScope() {
        val item = PublicProductCampaign(ProductCampaignScope.Selected(setOf("real-id")), "ویژهٔ همین مدل", false, false, null, null)
        val campaigns = mutableStateOf(listOf(item))
        compose.setContent {
            IraniyaraghTheme {
                CompositionLocalProvider(LocalProductCampaigns provides campaigns.value) {
                    ProductCard(ProductSummary("real-id", "یراق نمونه", "fixture", Money(10000.toBigInteger()), null, StockStatus.IN_STOCK, null), onClick = {})
                }
            }
        }
        compose.onNodeWithText("ویژهٔ همین مدل", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { campaigns.value = listOf(item.copy(scope = ProductCampaignScope.Selected(setOf("different-id")))) }
        compose.onNodeWithText("ویژهٔ همین مدل", useUnmergedTree = true).assertDoesNotExist()
    }
}
