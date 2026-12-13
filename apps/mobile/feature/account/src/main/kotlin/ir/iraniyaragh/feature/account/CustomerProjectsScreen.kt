package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel

@Composable
fun CustomerProjectsRoute(
    onSignIn: () -> Unit,
    onOpenCart: () -> Unit,
    onProduct: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: CustomerProjectsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    val visible = if (state.identity == identity) state else CustomerProjectsState(identity = identity, loading = identity != null)
    CustomerProjectsScreen(
        visible, onSignIn, onOpenCart, onProduct, viewModel::reload, viewModel::saveCart,
        viewModel::addToCart, viewModel::onTitle, modifier,
    )
}

@Composable
internal fun CustomerProjectsScreen(
    state: CustomerProjectsState,
    onSignIn: () -> Unit,
    onOpenCart: () -> Unit,
    onProduct: (String) -> Unit,
    onReload: () -> Unit,
    onSave: () -> Unit,
    onAdd: (String) -> Unit,
    onTitle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        item { SectionHeader(title = stringResource(R.string.projects_title)) }
        if (state.identity == null) {
            item {
                Text(stringResource(R.string.projects_sign_in_hint))
                Button(onClick = onSignIn) { Text(stringResource(R.string.loyalty_sign_in)) }
            }
        } else {
            if (state.loading || state.busy) item { LoadingRow() }
            state.loadError?.let { error ->
                item { ErrorRow(errorLabel(error, stringResource(R.string.projects_load_error)), onReload) }
            }
            state.actionError?.let { error ->
                item {
                    val message = when (error.code) {
                        "STALE_VERSION", "PROJECT_REVIEW_STATE" -> stringResource(R.string.projects_refresh_needed)
                        "CART_EMPTY" -> stringResource(R.string.projects_empty_cart)
                        else -> errorLabel(error, stringResource(R.string.projects_action_error))
                    }
                    ErrorRow(message, onReload)
                }
            }
            state.savedTitle?.let { title -> item { Text(stringResource(R.string.projects_saved, title)) } }
            state.addedTitle?.let { title ->
                item {
                    Text(stringResource(R.string.projects_added, title))
                    OutlinedButton(onClick = onOpenCart) { Text(stringResource(R.string.projects_open_cart)) }
                }
            }
            val projects = state.projects
            if (projects != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                        SectionHeader(title = stringResource(R.string.projects_save_cart))
                        OutlinedTextField(
                            state.titleDraft, onTitle, modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(stringResource(R.string.projects_title_hint)) }, enabled = !state.busy,
                        )
                        Button(onClick = onSave, enabled = !state.loading && !state.busy && state.titleDraft.isNotBlank()) {
                            Text(stringResource(R.string.projects_save_cart))
                        }
                    }
                }
                if (projects.isEmpty()) item { Text(stringResource(R.string.projects_empty)) }
                items(projects, key = { it.id }) { project ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(scale.spaceMd), verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                            SectionHeader(title = project.title)
                            if (project.items.isEmpty()) Text(stringResource(R.string.projects_empty_items))
                            project.items.forEach { entry ->
                                val label = "${entry.title} × ${Persian.formatNumber(entry.quantity.toLong())}"
                                val slug = entry.productSlug
                                if (slug == null) {
                                    Text(label)
                                    Text(stringResource(R.string.projects_item_unavailable), style = MaterialTheme.typography.bodySmall)
                                } else {
                                    TextButton(onClick = { onProduct(slug) }) { Text(label) }
                                }
                            }
                            OutlinedButton(
                                onClick = { onAdd(project.id) },
                                enabled = !state.loading && !state.busy &&
                                    project.items.isNotEmpty() && project.items.none { it.productSlug == null } &&
                                    state.addedProjectId != project.id,
                            ) { Text(stringResource(R.string.projects_add_cart)) }
                        }
                    }
                }
            }
        }
    }
}
