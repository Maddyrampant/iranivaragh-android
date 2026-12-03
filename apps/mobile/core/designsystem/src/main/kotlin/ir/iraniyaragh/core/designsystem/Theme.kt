package ir.iraniyaragh.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorException
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.MoneyFormatter
import java.math.BigInteger

private val LightColors = lightColorScheme(
    primary = Color(0xFF9A3412),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3E1509),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF1F1B18),
    surfaceVariant = Color(0xFFF3E8E2),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB38A),
    onPrimary = Color(0xFF4A1B08),
    primaryContainer = Color(0xFF6E2710),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003732),
    surface = Color(0xFF14110F),
    onSurface = Color(0xFFF4EDE8),
    surfaceVariant = Color(0xFF302722),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val InStockColor = Color(0xFF0F766E)
val LowStockColor = Color(0xFFB45309)

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_variable, FontWeight.Normal),
    Font(R.font.vazirmatn_variable, FontWeight.Medium),
    Font(R.font.vazirmatn_variable, FontWeight.SemiBold),
    Font(R.font.vazirmatn_variable, FontWeight.Bold),
)

data class DesignScale(
    val label: String,
    val spacingFactor: Float,
    val fontFactor: Float,
    val gridMinWidth: Dp,
    val cardWidth: Dp,
    val cardImageHeight: Dp,
    val bannerWidth: Dp,
    val bannerHeight: Dp,
    val heroHeight: Dp,
    val contentPadding: Dp,
    val touchTarget: Dp,
) {
    val spaceXxs: Dp = 2.dp * spacingFactor
    val spaceXs: Dp = 4.dp * spacingFactor
    val spaceSm: Dp = 8.dp * spacingFactor
    val spaceMd: Dp = 16.dp * spacingFactor
    val spaceLg: Dp = 24.dp * spacingFactor
    val spaceXl: Dp = 32.dp * spacingFactor
    val radiusSm: Dp = 10.dp * spacingFactor
    val radiusMd: Dp = 16.dp * spacingFactor
    val radiusLg: Dp = 24.dp * spacingFactor
    val elevation: Dp = 2.dp

    companion object {
        val Compact = DesignScale(
            label = "compact",
            spacingFactor = 0.85f,
            fontFactor = 0.94f,
            gridMinWidth = 140.dp,
            cardWidth = 150.dp,
            cardImageHeight = 128.dp,
            bannerWidth = 220.dp,
            bannerHeight = 124.dp,
            heroHeight = 196.dp,
            contentPadding = 12.dp,
            touchTarget = 48.dp,
        )
        val Regular = DesignScale(
            label = "regular",
            spacingFactor = 1f,
            fontFactor = 1f,
            gridMinWidth = 160.dp,
            cardWidth = 168.dp,
            cardImageHeight = 148.dp,
            bannerWidth = 260.dp,
            bannerHeight = 148.dp,
            heroHeight = 224.dp,
            contentPadding = 16.dp,
            touchTarget = 48.dp,
        )
        val Tablet = DesignScale(
            label = "tablet",
            spacingFactor = 1.15f,
            fontFactor = 1.06f,
            gridMinWidth = 180.dp,
            cardWidth = 188.dp,
            cardImageHeight = 168.dp,
            bannerWidth = 300.dp,
            bannerHeight = 170.dp,
            heroHeight = 256.dp,
            contentPadding = 24.dp,
            touchTarget = 56.dp,
        )
    }
}

val LocalDesignScale = staticCompositionLocalOf { DesignScale.Regular }

@Composable
fun designScale(): DesignScale = LocalDesignScale.current

private fun TextStyle.forScale(scale: DesignScale): TextStyle {
    val scaledLineHeight = if (lineHeight == TextUnit.Unspecified) lineHeight else lineHeight * scale.fontFactor
    return copy(
        fontFamily = Vazirmatn,
        fontSize = fontSize * scale.fontFactor,
        lineHeight = scaledLineHeight,
    )
}

private fun scaledTypography(scale: DesignScale): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.forScale(scale),
        displayMedium = base.displayMedium.forScale(scale),
        displaySmall = base.displaySmall.forScale(scale),
        headlineLarge = base.headlineLarge.forScale(scale),
        headlineMedium = base.headlineMedium.forScale(scale),
        headlineSmall = base.headlineSmall.forScale(scale),
        titleLarge = base.titleLarge.forScale(scale),
        titleMedium = base.titleMedium.forScale(scale),
        titleSmall = base.titleSmall.forScale(scale),
        bodyLarge = base.bodyLarge.forScale(scale),
        bodyMedium = base.bodyMedium.forScale(scale),
        bodySmall = base.bodySmall.forScale(scale),
        labelLarge = base.labelLarge.forScale(scale),
        labelMedium = base.labelMedium.forScale(scale),
        labelSmall = base.labelSmall.forScale(scale),
    )
}

@Composable
fun IraniyaraghTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val scale = when {
        widthDp < 360 -> DesignScale.Compact
        widthDp < 600 -> DesignScale.Regular
        else -> DesignScale.Tablet
    }
    CompositionLocalProvider(
        LocalDesignScale provides scale,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = scaledTypography(scale),
            content = content,
        )
    }
}

object IraniyaraghTokens {
    val SpacingXs = DesignScale.Regular.spaceXs
    val SpacingSm = DesignScale.Regular.spaceSm
    val SpacingMd = DesignScale.Regular.spaceMd
    val SpacingLg = DesignScale.Regular.spaceLg
    val SpacingXl = DesignScale.Regular.spaceXl
    val RadiusSm = DesignScale.Regular.radiusSm
    val RadiusMd = DesignScale.Regular.radiusMd
    val RadiusLg = DesignScale.Regular.radiusLg
    val CardElevation = DesignScale.Regular.elevation
}

@Composable
fun PriceText(
    amount: BigInteger,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    Text(
        text = MoneyFormatter.toman(amount, stringResource(R.string.currency_toman)),
        style = if (emphasized) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
fun LoadingRow(
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.loading),
    compact: Boolean = false,
) {
    val scale = designScale()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) scale.touchTarget else scale.touchTarget + scale.touchTarget),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(if (compact) scale.spaceMd else scale.spaceLg))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = scale.spaceSm),
        )
    }
}

@Composable
fun errorLabel(error: AppError?, fallback: String = stringResource(R.string.error_generic)): String {
    if (error == null) return fallback
    val message = error.message
    return when {
        error.kind == AppErrorKind.OFFLINE -> stringResource(R.string.error_offline)
        error.kind == AppErrorKind.TIMEOUT -> stringResource(R.string.error_timeout)
        error.kind == AppErrorKind.RATE_LIMITED -> stringResource(R.string.error_rate_limited)
        error.kind == AppErrorKind.UNAUTHORIZED -> stringResource(R.string.error_unauthorized)
        error.kind == AppErrorKind.VALIDATION -> stringResource(R.string.error_validation)
        error.kind == AppErrorKind.NOT_FOUND -> stringResource(R.string.error_not_found)
        !message.isNullOrBlank() -> message
        else -> fallback
    }
}

@Composable
fun errorLabel(throwable: Throwable?, fallback: String = stringResource(R.string.error_generic)): String =
    errorLabel((throwable as? AppErrorException)?.error, fallback)

@Composable
fun ErrorRow(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val scale = designScale()
    Card(
        modifier = modifier.fillMaxWidth().padding(vertical = scale.spaceSm),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(scale.radiusMd),
    ) {
        Column(Modifier.padding(scale.spaceMd)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(start = scale.spaceSm).weight(1f),
                )
            }
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .padding(top = scale.spaceSm)
                    .heightIn(min = scale.touchTarget),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(scale.spaceLg))
                Text(stringResource(R.string.action_retry), modifier = Modifier.padding(start = scale.spaceXs))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorRowPreview() {
    IraniyaraghTheme { ErrorRow(message = stringResource(R.string.error_generic), onRetry = {}) }
}
