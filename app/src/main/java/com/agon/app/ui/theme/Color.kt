package com.agon.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand Core Palette - ایرانی یراق (Iraniyaragh)
val DeepGreen = Color(0xFF124438)
val DeepGreenDark = Color(0xFF0B2D25)
val DeepGreenContainer = Color(0xFFD5E8E2)
val OnDeepGreenContainer = Color(0xFF08261E)

val Emerald = Color(0xFF237A57)
val EmeraldLight = Color(0xFF4CA982)
val EmeraldContainer = Color(0xFFCDEEE0)
val OnEmeraldContainer = Color(0xFF0A2E20)

val Ivory = Color(0xFFF7F8F5)
val IvorySurfaceLow = Color(0xFFF0F2ED)
val IvorySurface = Color(0xFFFFFFFF)
val IvorySurfaceHigh = Color(0xFFE7EBE4)
val IvorySurfaceHighest = Color(0xFFDCE1D9)

val Charcoal = Color(0xFF17211E)
val CharcoalSurface = Color(0xFF1E2925)
val CharcoalSurfaceHigh = Color(0xFF273530)
val CharcoalSurfaceHighest = Color(0xFF32423D)

val MetallicGray = Color(0xFF89938F)
val MetallicGrayLight = Color(0xFFB3BCB8)
val MetallicGrayDark = Color(0xFF5D6763)
val OutlineIvory = Color(0xFFD4DBD6)
val OutlineCharcoal = Color(0xFF3B4944)

val BronzeAccent = Color(0xFFB58A55)
val BronzeLight = Color(0xFFD6AE7C)
val BronzeContainer = Color(0xFFF5E8D6)
val OnBronzeContainer = Color(0xFF3A270F)

// Semantic Status Colors
val SuccessGreen = Color(0xFF1F7A4C)
val SuccessContainerLight = Color(0xFFD9F3E4)
val SuccessContainerDark = Color(0xFF123C27)

val WarningAmber = Color(0xFFC77D1A)
val WarningContainerLight = Color(0xFFFEF0D6)
val WarningContainerDark = Color(0xFF3D2708)

val ErrorCrimson = Color(0xFFB8332A)
val ErrorContainerLight = Color(0xFFFBE2DF)
val ErrorContainerDark = Color(0xFF451410)

val InfoSteel = Color(0xFF2B6B84)
val InfoContainerLight = Color(0xFFDCEEF5)
val InfoContainerDark = Color(0xFF11313D)

@Immutable
data class BrandSemanticColors(
    val deepGreen: Color,
    val emerald: Color,
    val bronze: Color,
    val bronzeContainer: Color,
    val onBronzeContainer: Color,
    val metallicGray: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val cachedBadgeBg: Color,
)

val LightBrandColors = BrandSemanticColors(
    deepGreen = DeepGreen,
    emerald = Emerald,
    bronze = BronzeAccent,
    bronzeContainer = BronzeContainer,
    onBronzeContainer = OnBronzeContainer,
    metallicGray = MetallicGray,
    success = SuccessGreen,
    successContainer = SuccessContainerLight,
    warning = WarningAmber,
    warningContainer = WarningContainerLight,
    info = InfoSteel,
    infoContainer = InfoContainerLight,
    cardBorder = OutlineIvory,
    subtleSurface = IvorySurfaceLow,
    cachedBadgeBg = Color(0xFFEAECE6),
)

val DarkBrandColors = BrandSemanticColors(
    deepGreen = EmeraldLight,
    emerald = EmeraldLight,
    bronze = BronzeLight,
    bronzeContainer = Color(0xFF3D2B16),
    onBronzeContainer = Color(0xFFF7E5CE),
    metallicGray = MetallicGrayLight,
    success = Color(0xFF56C288),
    successContainer = SuccessContainerDark,
    warning = Color(0xFFF2B04D),
    warningContainer = WarningContainerDark,
    info = Color(0xFF6BB7D4),
    infoContainer = InfoContainerDark,
    cardBorder = OutlineCharcoal,
    subtleSurface = CharcoalSurface,
    cachedBadgeBg = Color(0xFF283430),
)

val LocalBrandColors = staticCompositionLocalOf { LightBrandColors }
