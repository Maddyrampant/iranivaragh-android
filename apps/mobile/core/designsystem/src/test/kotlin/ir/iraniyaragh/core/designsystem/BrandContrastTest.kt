package ir.iraniyaragh.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandContrastTest {
    @Test
    fun `light and dark text and controls have sufficient contrast`() {
        listOf(BrandLightColors, BrandDarkColors).forEach { palette ->
            val pairs = listOf(
                "primary" to (palette.onPrimary to palette.primary),
                "primary container" to (palette.onPrimaryContainer to palette.primaryContainer),
                "screen" to (palette.onBackground to palette.background),
                "main text" to (palette.onSurface to palette.surface),
                "secondary text" to (palette.onSurfaceVariant to palette.surfaceVariant),
                "navigation labels" to (palette.onSurfaceVariant to palette.surfaceContainer),
                "error" to (palette.onError to palette.error),
                "error container" to (palette.onErrorContainer to palette.errorContainer),
                "success on card" to ((if (palette.isIraniyaraghDark()) BrandColors.successDark else BrandColors.successLight) to palette.surface),
                "low stock on card" to ((if (palette.isIraniyaraghDark()) BrandColors.warningDark else BrandColors.warningLight) to palette.surface),
            )
            pairs.forEach { (label, colors) ->
                val ratio = contrast(colors.first, colors.second)
                assertTrue("$label: $ratio is below 4.5", ratio >= 4.5f)
            }
            assertTrue("Control outline", contrast(palette.outline, palette.surface) >= 3f)
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
    }
}
