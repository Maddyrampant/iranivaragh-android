package ir.iraniyaragh.core.network

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.PaymentHandoffLauncher
import ir.iraniyaragh.core.model.PaymentRedirectPolicy
import java.net.URI
import javax.inject.Inject

class PaymentHandoffLauncherImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val policy: PaymentRedirectPolicy,
) : PaymentHandoffLauncher {
    override fun launch(url: String): AppResult<Unit> = runCatching {
        val uri = URI(url)
        val host = uri.host?.lowercase()
        if (uri.scheme?.lowercase() != "https" || host == null || host !in policy.allowedHosts) {
            return AppResult.Failure(
                AppError(AppErrorKind.VALIDATION, code = "PAYMENT_REDIRECT_REJECTED"),
            )
        }
        val intent = CustomTabsIntent.Builder().build()
        intent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.launchUrl(context, url.toUri())
        AppResult.Success(Unit)
    }.getOrElse { AppResult.Failure(AppError(AppErrorKind.UNKNOWN, cause = it)) }
}
