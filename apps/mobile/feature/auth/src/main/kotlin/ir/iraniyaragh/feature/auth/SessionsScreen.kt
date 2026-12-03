package ir.iraniyaragh.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.CustomerSession
import java.time.format.DateTimeFormatter

@Composable
fun SessionsRoute(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SessionsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.currentSessionRevoked) {
        if (state.currentSessionRevoked) onSignedOut()
    }
    SessionsScreen(
        state = state,
        onRetry = viewModel::load,
        onRevoke = viewModel::revoke,
        modifier = modifier,
    )
}

@Composable
fun SessionsScreen(
    state: SessionsUiState,
    onRetry: () -> Unit,
    onRevoke: (CustomerSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.sessions_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading && state.sessions.isEmpty()) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(ir.iraniyaragh.core.designsystem.R.string.error_generic)),
                onRetry = onRetry,
            )
        }
        if (state.sessions.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.sessions_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onRetry,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                items(state.sessions, key = { it.sessionId }) { session ->
                    SessionCard(
                        session = session,
                        onRevoke = { onRevoke(session) },
                        enabled = !state.isLoading,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: CustomerSession, onRevoke: () -> Unit, enabled: Boolean) {
    val scale = designScale()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(scale.spaceMd)) {
            Text(
                text = session.deviceName ?: stringResource(R.string.sessions_unknown_device),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    R.string.sessions_created_at,
                    Persian.toPersianDigits(DateTimeFormatter.ISO_INSTANT.format(session.createdAt)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (session.current) {
                    Text(stringResource(R.string.sessions_current), color = MaterialTheme.colorScheme.primary)
                }
                Button(onClick = onRevoke, enabled = enabled) {
                    Text(
                        stringResource(
                            if (session.current) R.string.sessions_sign_out_current else R.string.sessions_revoke,
                        ),
                    )
                }
            }
        }
    }
}
