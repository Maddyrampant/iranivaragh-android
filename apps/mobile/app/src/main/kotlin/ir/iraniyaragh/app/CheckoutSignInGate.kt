package ir.iraniyaragh.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.designsystem.IraniyaraghTokens

@Composable
internal fun CheckoutSignInGate(
    nativeSignInAvailable: Boolean,
    onNativeSignIn: () -> Unit,
    onWebAccount: () -> Unit,
    onBackToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(IraniyaraghTokens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingMd),
    ) {
        Text(stringResource(R.string.checkout_gate_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(
                if (nativeSignInAvailable) R.string.checkout_gate_native_message else R.string.checkout_gate_web_message,
            ),
        )
        Button(
            onClick = if (nativeSignInAvailable) onNativeSignIn else onWebAccount,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (nativeSignInAvailable) R.string.checkout_gate_sign_in else R.string.checkout_gate_web_account,
                ),
            )
        }
        OutlinedButton(onClick = onBackToCart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.checkout_gate_back))
        }
    }
}
