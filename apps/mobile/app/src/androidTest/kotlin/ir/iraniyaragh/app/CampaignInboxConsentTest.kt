package ir.iraniyaragh.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.feature.account.InboxCampaignConsentSection
import ir.iraniyaragh.feature.account.InboxCampaignConsentState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CampaignInboxConsentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun noOptInOnDisplayAndBothConfirmedStatesHaveExplicitActions() {
        var requests = 0
        val state = mutableStateOf(InboxCampaignConsentState())
        compose.setContent {
            IraniyaraghTheme {
                InboxCampaignConsentSection(state.value, { requests++ }, {})
            }
        }
        compose.onNodeWithText("دریافت پیام پیشنهادها را فعال کن").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(0, requests)
            state.value = state.value.copy(enabled = false)
        }
        compose.onNodeWithText("دریافت پیام پیشنهادها را فعال کن").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle {
            assertEquals(1, requests)
            state.value = state.value.copy(enabled = true)
        }
        compose.onNodeWithText("دریافت پیام پیشنهادها را قطع کن").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { assertEquals(2, requests) }
    }
}
