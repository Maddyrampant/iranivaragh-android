package ir.iraniyaragh.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel

@Composable
fun AuthRoute(
    onAuthenticated: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: AuthViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSignedIn) {
        if (state.isSignedIn) onAuthenticated()
    }
    AuthScreen(
        state = state,
        onMobileChange = viewModel::onMobileChange,
        onRequestOtp = viewModel::requestOtp,
        onCodeChange = viewModel::onCodeChange,
        onDeviceNameChange = viewModel::onDeviceNameChange,
        onVerifyOtp = viewModel::verifyOtp,
        onRetry = {
            if (state.challengeId != null) viewModel.verifyOtp() else viewModel.requestOtp()
        },
        onPrivacyClick = onPrivacyClick,
        modifier = modifier,
    )
}

@Composable
fun AuthScreen(
    state: AuthUiState,
    onMobileChange: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onCodeChange: (String) -> Unit,
    onDeviceNameChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onRetry: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val focusManager = LocalFocusManager.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.auth_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.auth_privacy_disclosure),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onPrivacyClick, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.auth_privacy_link))
        }
        OutlinedTextField(
            value = state.mobile,
            onValueChange = onMobileChange,
            label = { Text(stringResource(R.string.auth_mobile)) },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    if (!state.isLoading) onRequestOtp()
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onRequestOtp,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.auth_request_otp))
        }
        if (state.challengeId != null) {
            OutlinedTextField(
                value = state.code,
                onValueChange = onCodeChange,
                label = { Text(stringResource(R.string.auth_otp_code)) },
                singleLine = true,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.deviceName,
                onValueChange = onDeviceNameChange,
                label = { Text(stringResource(R.string.auth_device_name)) },
                singleLine = true,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        if (!state.isLoading) onVerifyOtp()
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.auth_delivery_status),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onVerifyOtp,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.auth_verify_otp))
            }
        }
        if (state.isLoading) LoadingRow()
        state.error?.let { error ->
            ErrorRow(message = errorMessage(error), onRetry = onRetry)
        }
    }
}

@Composable
private fun errorMessage(error: AppError): String = when (error.code) {
    AUTH_ERROR_INVALID_MOBILE -> stringResource(R.string.error_invalid_mobile)
    AUTH_ERROR_INVALID_CODE -> stringResource(R.string.error_invalid_code)
    AUTH_ERROR_NO_CHALLENGE -> stringResource(R.string.error_no_challenge)
    else -> errorLabel(error)
}

@Preview(showBackground = true)
@Composable
private fun AuthScreenPreview() {
    IraniyaraghTheme {
        AuthScreen(
            state = AuthUiState(),
            onMobileChange = {},
            onRequestOtp = {},
            onCodeChange = {},
            onDeviceNameChange = {},
            onVerifyOtp = {},
            onRetry = {},
            onPrivacyClick = {},
        )
    }
}
