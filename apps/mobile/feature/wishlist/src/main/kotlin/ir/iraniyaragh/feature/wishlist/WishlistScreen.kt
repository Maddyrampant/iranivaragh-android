package ir.iraniyaragh.feature.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.designsystem.IraniyaraghTokens
import ir.iraniyaragh.core.designsystem.LoadingRow

@Composable
fun WishlistRoute(
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: WishlistViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentSession by viewModel.currentSession.collectAsStateWithLifecycle()
    WishlistScreen(
        state = if (state.identity == currentSession) state else WishlistUiState(identity = currentSession, isLoading = true),
        onReload = viewModel::load,
        onToggle = viewModel::toggle,
        onProductClick = onProductClick,
        onDismissError = viewModel::dismissError,
        modifier = modifier,
    )
}

@Composable
fun WishlistScreen(
    state: WishlistUiState,
    onReload: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onProductClick: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(IraniyaraghTokens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingMd),
    ) {
        Text(stringResource(R.string.wishlist_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(
                if (state.identity == null) R.string.wishlist_guest_notice else R.string.wishlist_synced_notice,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = stringResource(ir.iraniyaragh.core.designsystem.R.string.error_generic),
                onRetry = onDismissError,
            )
        }
        if (state.entries.isEmpty() && !state.isLoading) {
            Text(stringResource(R.string.wishlist_empty), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingSm),
        ) {
            items(state.entries, key = { it.slug }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = true, onCheckedChange = { checked ->
                        if (!checked) onToggle(entry.slug, false)
                    })
                    OutlinedButton(
                        onClick = { onProductClick(entry.slug) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(entry.slug)
                    }
                    if (entry.isLocal) {
                        Text(stringResource(R.string.wishlist_local), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        OutlinedButton(onClick = onReload, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry))
        }
    }
}
