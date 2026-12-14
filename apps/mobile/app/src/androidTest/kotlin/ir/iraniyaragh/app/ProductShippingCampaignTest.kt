package ir.iraniyaragh.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.model.Money
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.PublicShippingCampaign
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.ui.LocalPublicShippingCampaign
import ir.iraniyaragh.core.ui.ProductCard
import java.time.Instant
import org.junit.Rule
import org.junit.Test

class ProductShippingCampaignTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsPreciseThresholdAndCitiesOnlyWhenCampaignExistsAndProductIsPurchasable() {
        val candidate = PublicShippingCampaign(listOf("تهران", "کرج"), Money(200_000_001.toBigInteger()), null, Instant.MAX)
        val campaign = mutableStateOf<PublicShippingCampaign?>(candidate)
        val stock = mutableStateOf(StockStatus.IN_STOCK)
        compose.setContent {
            IraniyaraghTheme {
                CompositionLocalProvider(LocalPublicShippingCampaign provides campaign.value) {
                    ProductCard(ProductSummary("id", "محصول تست", "sku", Money(1000.toBigInteger()), null, stock.value, null), onClick = {})
                }
            }
        }
        compose.onNodeWithText("ارسال رایگان به تهران و کرج", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("خرید بالای ۲۰ میلیون تومان", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { stock.value = StockStatus.OUT_OF_STOCK }
        compose.onNodeWithText("ارسال رایگان به تهران و کرج", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle {
            stock.value = StockStatus.IN_STOCK
            campaign.value = null
        }
        compose.onNodeWithText("ارسال رایگان به تهران و کرج", useUnmergedTree = true).assertDoesNotExist()
    }
}
