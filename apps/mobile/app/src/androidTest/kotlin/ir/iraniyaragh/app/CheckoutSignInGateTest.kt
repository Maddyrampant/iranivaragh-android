package ir.iraniyaragh.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CheckoutSignInGateTest {
    @get:Rule val compose = createComposeRule()

    @Test fun websiteFallbackDisclosesCartBoundaryAndKeepsReturnAction() {
        val clicks = showGate(native = false)
        compose.onNodeWithText("سبد داخل برنامه خودکار به مرورگر منتقل نمی‌شود.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("ادامه در سایت ایرانی یراق").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("بازگشت به سبد خرید").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("ورود به حساب مشتری").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("web", "cart"), clicks) }
    }

    @Test fun nativeChoiceStaysInAppAndExplainsCartReview() {
        val clicks = showGate(native = true)
        compose.onNodeWithText("بعد از ورود، به سبد برمی‌گردید", substring = true).assertIsDisplayed()
        compose.onNodeWithText("ورود به حساب مشتری").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("ادامه در سایت ایرانی یراق").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("native"), clicks) }
    }

    private fun showGate(native: Boolean): MutableList<String> = mutableListOf<String>().also { clicks ->
        compose.setContent {
            IraniyaraghTheme {
                CheckoutSignInGate(
                    nativeSignInAvailable = native,
                    onNativeSignIn = { clicks += "native" },
                    onWebAccount = { clicks += "web" },
                    onBackToCart = { clicks += "cart" },
                )
            }
        }
    }
}
