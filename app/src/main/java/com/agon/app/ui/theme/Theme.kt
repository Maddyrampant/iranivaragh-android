package com.agon.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = DeepGreenContainer,
    onPrimaryContainer = OnDeepGreenContainer,
    secondary = Emerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = BronzeAccent,
    onTertiary = Color.White,
    tertiaryContainer = BronzeContainer,
    onTertiaryContainer = OnBronzeContainer,
    background = Ivory,
    onBackground = Charcoal,
    surface = IvorySurface,
    onSurface = Charcoal,
    surfaceVariant = IvorySurfaceLow,
    onSurfaceVariant = MetallicGrayDark,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = IvorySurfaceHigh,
    surfaceContainerHigh = IvorySurfaceHighest,
    outline = OutlineIvory,
    outlineVariant = Color(0xFFE2E6E1),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF4F130F),
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = Color(0xFF062119),
    primaryContainer = DeepGreen,
    onPrimaryContainer = Color(0xFFD1ECE3),
    secondary = BronzeLight,
    onSecondary = Color(0xFF2D1D08),
    secondaryContainer = Color(0xFF1A4E3C),
    onSecondaryContainer = Color(0xFFCDEEE0),
    tertiary = BronzeLight,
    onTertiary = Color(0xFF2D1D08),
    tertiaryContainer = Color(0xFF3E2C15),
    onTertiaryContainer = Color(0xFFF6E4CE),
    background = Charcoal,
    onBackground = Ivory,
    surface = CharcoalSurface,
    onSurface = Ivory,
    surfaceVariant = CharcoalSurfaceHigh,
    onSurfaceVariant = MetallicGrayLight,
    surfaceContainerLowest = Color(0xFF121A17),
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceHigh,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    outline = OutlineCharcoal,
    outlineVariant = Color(0xFF2C3833),
    error = Color(0xFFEF8A83),
    onError = Color(0xFF47100C),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFCDAD7),
)

object IraniyaraghTheme {
    val brandColors: BrandSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBrandColors.current
}

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val brandColors = if (darkTheme) DarkBrandColors else LightBrandColors

    CompositionLocalProvider(LocalBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IraniyaraghTypography,
            shapes = IraniyaraghShapes,
            content = content,
        )
    }
}
