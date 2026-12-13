package ir.iraniyaragh.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Official blue and steel identity. Success green is reserved for status. */
object BrandColors {
    val blue = Color(0xFF0054B8)
    val brightBlue = Color(0xFF168AFF)
    val deepBlue = Color(0xFF003070)
    val silver = Color(0xFFC4CAD3)
    val steel = Color(0xFF87919F)
    val navy = Color(0xFF101827)
    val successLight = Color(0xFF167447)
    val successDark = Color(0xFF62D99A)
    val errorLight = Color(0xFFB42332)
    val errorDark = Color(0xFFFF8993)
    val warningLight = Color(0xFF9A6500)
    val warningDark = Color(0xFFF3C46A)
    val infoLight = blue
    val infoDark = Color(0xFF75B6FF)
}

internal val BrandLightColors = lightColorScheme(
    primary = BrandColors.blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F1FF),
    onPrimaryContainer = BrandColors.deepBlue,
    secondary = Color(0xFF5D6878),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EDF3),
    onSecondaryContainer = BrandColors.navy,
    tertiary = BrandColors.deepBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE8F1FF),
    onTertiaryContainer = BrandColors.deepBlue,
    background = Color(0xFFF4F6F9),
    onBackground = BrandColors.navy,
    surface = Color.White,
    onSurface = BrandColors.navy,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = Color(0xFF5D6878),
    surfaceContainer = Color(0xFFE8EDF3),
    surfaceContainerLow = Color(0xFFF4F6F9),
    surfaceContainerLowest = Color.White,
    surfaceContainerHigh = Color(0xFFDFE8F3),
    surfaceContainerHighest = Color(0xFFDCE2EA),
    surfaceTint = BrandColors.blue,
    outline = BrandColors.steel,
    outlineVariant = Color(0xFFDCE2EA),
    error = BrandColors.errorLight,
    onError = Color.White,
    errorContainer = Color(0xFFFCE2E5),
    onErrorContainer = Color(0xFF741824),
    inverseSurface = Color(0xFF203044),
    inverseOnSurface = Color(0xFFF2F5FA),
    inversePrimary = BrandColors.infoDark,
)

internal val BrandDarkColors = darkColorScheme(
    primary = Color(0xFF318CFF),
    onPrimary = Color(0xFF0B111B),
    primaryContainer = Color(0xFF203E62),
    onPrimaryContainer = Color(0xFFD5E7FF),
    secondary = BrandColors.silver,
    onSecondary = BrandColors.navy,
    secondaryContainer = Color(0xFF29394C),
    onSecondaryContainer = Color(0xFFF2F5FA),
    tertiary = BrandColors.infoDark,
    onTertiary = Color(0xFF0B111B),
    tertiaryContainer = Color(0xFF203E62),
    onTertiaryContainer = Color(0xFFD5E7FF),
    background = Color(0xFF0B111B),
    onBackground = Color(0xFFF2F5FA),
    surface = Color(0xFF131D2B),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = Color(0xFF1B293B),
    onSurfaceVariant = Color(0xFFA8B5C6),
    surfaceContainer = Color(0xFF203044),
    surfaceContainerLow = Color(0xFF131D2B),
    surfaceContainerLowest = Color(0xFF0B111B),
    surfaceContainerHigh = Color(0xFF26374B),
    surfaceContainerHighest = Color(0xFF29394C),
    surfaceTint = Color(0xFF318CFF),
    outline = Color(0xFF687A90),
    outlineVariant = Color(0xFF2A394C),
    error = BrandColors.errorDark,
    onError = Color(0xFF41000A),
    errorContainer = Color(0xFF651B27),
    onErrorContainer = Color(0xFFFFDCE1),
    inverseSurface = Color(0xFFF2F5FA),
    inverseOnSurface = BrandColors.navy,
    inversePrimary = BrandColors.blue,
)

internal fun ColorScheme.isIraniyaraghDark() = background == BrandDarkColors.background
