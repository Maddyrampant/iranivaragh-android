package ir.iraniyaragh.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.feature.cart.CartCouponSection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CouponAccountFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun guestSeesSignInInsteadOfAnUnusableCouponForm() {
        val actions = show(signedIn = false, activeCode = null)
        compose.onNodeWithText("برای بررسی و اعمال کد تخفیف", substring = true).assertIsDisplayed()
        compose.onNodeWithText("ورود برای کد تخفیف").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("WELCOME").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("sign-in"), actions) }
    }

    @Test fun customerCanRemoveTheServerConfirmedCouponWithoutResubmittingIt() {
        val actions = show(signedIn = true, activeCode = "WELCOME")
        compose.onNodeWithText("کد اعمال‌شده: WELCOME").assertIsDisplayed()
        compose.onNodeWithText("حذف کد تخفیف").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { assertEquals(listOf("remove"), actions) }
    }

    @Test fun nativeGuestCanSaveAndClearADraftWithoutApplying() {
        val actions = mutableListOf<String>()
        compose.setContent {
            var saved by remember { mutableStateOf<String?>(null) }
            IraniyaraghTheme {
                CartCouponSection(
                    signedIn = false,
                    busy = false,
                    input = "WELCOME",
                    activeCode = null,
                    inputError = null,
                    onInput = {},
                    onApply = { actions += "apply" },
                    onRemove = { actions += "remove" },
                    onSignIn = { actions += "sign-in" },
                    guestDraft = saved,
                    onSaveGuestCoupon = { actions += "save"; saved = "WELCOME" },
                    onClearGuestCoupon = { actions += "clear"; saved = null },
                )
            }
        }
        compose.onNodeWithText("اعمال کد").assertDoesNotExist()
        compose.onNodeWithText("ذخیره برای بعد از ورود").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("کد WELCOME ذخیره شد.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("حذف کد ذخیره‌شده").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("کد WELCOME ذخیره شد.", substring = true).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("save", "clear"), actions) }
    }

    private fun show(signedIn: Boolean, activeCode: String?): MutableList<String> = mutableListOf<String>().also { clicks ->
        compose.setContent {
            IraniyaraghTheme {
                CartCouponSection(
                    signedIn = signedIn,
                    busy = false,
                    input = "WELCOME",
                    activeCode = activeCode,
                    inputError = null,
                    onInput = {},
                    onApply = { clicks += "apply" },
                    onRemove = { clicks += "remove" },
                    onSignIn = { clicks += "sign-in" },
                )
            }
        }
    }
}
