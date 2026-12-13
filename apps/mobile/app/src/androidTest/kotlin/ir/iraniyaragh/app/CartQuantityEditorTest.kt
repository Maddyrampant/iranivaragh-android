package ir.iraniyaragh.app

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.feature.cart.CartQuantityEditorDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CartQuantityEditorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun manualEntryRequiresConfirmationAndUsesActualStockLimit() {
        val confirmed = mutableListOf<Int>()
        compose.setContent {
            IraniyaraghTheme {
                CartQuantityEditorDialog("پایه نمونه", 1, 230, { confirmed += it }, {})
            }
        }
        val input = compose.onNodeWithText("تعداد کالا")
        val save = compose.onNodeWithText("ثبت تعداد")
        save.assertIsNotEnabled()
        input.performTextReplacement("۲۳۱")
        save.assertIsNotEnabled()
        input.performTextReplacement("۲۳۰")
        compose.runOnIdle { assertEquals(emptyList<Int>(), confirmed) }
        save.performClick()
        compose.runOnIdle { assertEquals(listOf(230), confirmed) }
    }
}
