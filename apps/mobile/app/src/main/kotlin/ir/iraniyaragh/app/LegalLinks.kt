package ir.iraniyaragh.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.ContactLink
import ir.iraniyaragh.core.ui.CarouselRow

object LegalLinks {
    const val ACCOUNT_URL = "https://iraniyaragh.com/account"
    const val PRIVACY_URL = "https://iraniyaragh.com/policies/privacy"
    const val TERMS_URL = "https://iraniyaragh.com/policies/terms"
    const val DISCLOSURE_URL = "https://iraniyaragh.com/contact"

    val all = listOf(PRIVACY_URL, TERMS_URL, DISCLOSURE_URL)
}

internal fun openVerifiedLink(context: Context, url: String) {
    require(url in LegalLinks.all || url == LegalLinks.ACCOUNT_URL) { "Unverified link: $url" }
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

internal fun openContactLink(context: Context, link: ContactLink) {
    val value = link.value.trim()
    if (value.isEmpty()) return
    val uri = when {
        value.startsWith("https://", ignoreCase = true) -> Uri.parse(value)
        value.startsWith("tel:", ignoreCase = true) || value.startsWith("mailto:", ignoreCase = true) ->
            Uri.parse(value)
        value.contains('@') && !value.contains(' ') -> Uri.parse("mailto:$value")
        value.all { it.isDigit() || it in " +-()" } -> Uri.parse("tel:${value.filter { it.isDigit() || it == '+' }}")
        else -> Uri.parse("https://${value.removePrefix("//")}")
    }
    if (uri.scheme?.lowercase() !in setOf("https", "tel", "mailto")) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) {
    }
}

@Composable
fun LegalLinksRow(
    onPrivacyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onDisclosureClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val links = listOf(
        stringResource(R.string.legal_privacy) to onPrivacyClick,
        stringResource(R.string.legal_terms) to onTermsClick,
        stringResource(R.string.legal_disclosure) to onDisclosureClick,
    )
    CarouselRow(
        items = links,
        modifier = modifier.padding(horizontal = scale.spaceSm),
        key = { it.first },
    ) { (label, onClick) ->
        TextButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = scale.touchTarget),
        ) {
            Text(label)
        }
    }
}

@Composable
fun LegalLinksRow(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LegalLinksRow(
        onPrivacyClick = { openVerifiedLink(context, LegalLinks.PRIVACY_URL) },
        onTermsClick = { openVerifiedLink(context, LegalLinks.TERMS_URL) },
        onDisclosureClick = { openVerifiedLink(context, LegalLinks.DISCLOSURE_URL) },
        modifier = modifier,
    )
}
