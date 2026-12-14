package ir.iraniyaragh.app

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.feature.auth.AuthScreen
import ir.iraniyaragh.feature.auth.AuthUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegalLinksAccessibilityTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun legalLinksAreVisibleAndActionable() {
        val clicks = mutableListOf<String>()
        composeTestRule.setContent {
            IraniyaraghTheme {
                LegalLinksRow(
                    onPrivacyClick = { clicks += "privacy" },
                    onTermsClick = { clicks += "terms" },
                    onDisclosureClick = { clicks += "disclosure" },
                )
            }
        }

        listOf("حریم خصوصی", "قوانین فروش", "اطلاعات فروشنده").forEach { label ->
            composeTestRule.onNodeWithText(label)
                .assert(hasClickAction())
                .assertHeightIsAtLeast(48.dp)
        }
        composeTestRule.onNodeWithText("قوانین فروش").performClick()
        assertEquals(listOf("terms"), clicks)
    }

    @Test
    fun customerLoginShowsPurposeAndPolicyBeforeRequestingOtp() {
        var policyClicks = 0
        var otpRequests = 0
        composeTestRule.setContent {
            IraniyaraghTheme {
                AuthScreen(
                    state = AuthUiState(),
                    onMobileChange = {},
                    onRequestOtp = { otpRequests++ },
                    onCodeChange = {},
                    onDeviceNameChange = {},
                    onVerifyOtp = {},
                    onRetry = {},
                    onPrivacyClick = { policyClicks++ },
                )
            }
        }

        composeTestRule.onNodeWithText(
            "شماره موبایل برای ارسال کد تأیید و ورود به حساب استفاده می‌شود.",
            substring = true,
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("سیاست حریم خصوصی")
            .assert(hasClickAction())
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.runOnIdle {
            assertEquals(1, policyClicks)
            assertEquals(0, otpRequests)
        }
    }

}
