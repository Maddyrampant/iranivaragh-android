package ir.iraniyaragh.app

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.feature.home.HomeScreen
import ir.iraniyaragh.feature.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityContractTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun themeUsesRtlLayoutDirection() {
        composeTestRule.setContent {
            IraniyaraghTheme {
                val direction = LocalLayoutDirection.current
                Text(text = if (direction == LayoutDirection.Rtl) "RTL active" else "LTR active")
            }
        }
        composeTestRule.onNodeWithText("RTL active").assertIsDisplayed()
    }

    @Test
    fun textRemainsAddressableAtTwoHundredPercentScale() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                IraniyaraghTheme {
                    Text("متن در مقیاس دویست درصد")
                }
            }
        }
        composeTestRule.onNodeWithText("متن در مقیاس دویست درصد").assertIsDisplayed()
    }

    @Test
    fun errorRowExposesRetryWithAccessibleTouchTarget() {
        var retries = 0
        composeTestRule.setContent {
            IraniyaraghTheme {
                ErrorRow(message = "خطای آزمون", onRetry = { retries += 1 })
            }
        }
        composeTestRule.onNodeWithText("خطای آزمون").assertIsDisplayed()
        composeTestRule.onNodeWithText("تلاش دوباره")
            .assert(hasClickAction())
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, retries)
    }

    @Test
    fun homeShowsSkeletonInsteadOfEmptyStateWhileLoading() {
        composeTestRule.setContent {
            IraniyaraghTheme {
                HomeScreen(
                    state = HomeUiState(isLoading = true),
                    onRetry = {},
                    onProductClick = {},
                    onCategoryClick = {},
                    onBrandClick = {},
                    onSearchClick = {},
                    onShopClick = {},
                )
            }
        }
        composeTestRule.onNodeWithText("محصولی برای نمایش وجود ندارد.").assertIsNotDisplayed()
    }

    @Test
    fun homeShowsEmptyStateWithoutContent() {
        composeTestRule.setContent {
            IraniyaraghTheme {
                HomeScreen(
                    state = HomeUiState(),
                    onRetry = {},
                    onProductClick = {},
                    onCategoryClick = {},
                    onBrandClick = {},
                    onSearchClick = {},
                    onShopClick = {},
                )
            }
        }
        composeTestRule.onNodeWithText("محصولی برای نمایش وجود ندارد.").assertIsDisplayed()
    }

    @Test
    fun homeExposesRetryAfterFailure() {
        composeTestRule.setContent {
            IraniyaraghTheme {
                HomeScreen(
                    state = HomeUiState(error = AppError(kind = AppErrorKind.OFFLINE)),
                    onRetry = {},
                    onProductClick = {},
                    onCategoryClick = {},
                    onBrandClick = {},
                    onSearchClick = {},
                    onShopClick = {},
                )
            }
        }
        composeTestRule.onNodeWithText("تلاش دوباره").assert(hasClickAction()).assertIsDisplayed()
    }
}
