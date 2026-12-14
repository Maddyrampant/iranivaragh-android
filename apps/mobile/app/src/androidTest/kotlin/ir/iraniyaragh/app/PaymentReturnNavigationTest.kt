package ir.iraniyaragh.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test

class PaymentReturnNavigationTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun coldStartShowsThePaymentResultWithoutClaimingSuccess() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("https://iraniyaragh.com/payment/fixture-order-123/result")
        }
        ActivityScenario.launch<MainActivity>(intent).use {
            compose.waitUntil(20_000) {
                compose.onAllNodesWithText("نتیجه پرداخت").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("نتیجه پرداخت").assertIsDisplayed()
            compose.onNodeWithText("مشاهده سفارش").assertIsDisplayed()
            compose.onNodeWithText("پرداخت با موفقیت تأیید شد.").assertDoesNotExist()
        }
    }
}
