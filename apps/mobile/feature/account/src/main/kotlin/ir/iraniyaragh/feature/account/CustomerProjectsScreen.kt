package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ir.iraniyaragh.core.model.CustomerProject
import ir.iraniyaragh.core.model.ProjectQuantity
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
        viewModel::addToCart, viewModel::onTitle, viewModel::edit, viewModel::duplicate, viewModel::remove, viewModel::clearActionError, modifier,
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
    onEdit: (CustomerProject, String, List<ProjectQuantity>) -> Unit,
    onDuplicate: (CustomerProject, String) -> Unit,
    onRemove: (CustomerProject) -> Unit,
    onDialogOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    var dialog by remember(state.identity) { mutableStateOf<ProjectDialog?>(null) }
    LaunchedEffect(state.changeCounter) { if (state.changeCounter > 0) dialog = null }
    dialog?.let { mode ->
        val fresh = state.projects.orEmpty().any { it.id == mode.project.id && it.version == mode.project.version }
        ProjectActionDialog(
            mode = mode,
            busy = state.busy,
            fresh = fresh,
            error = state.actionError,
            onClose = { dialog = null },
            onReload = onReload,
            onEdit = onEdit,
            onDuplicate = onDuplicate,
            onRemove = onRemove,
        )
    }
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
            state.projectChange?.let { change ->
                item {
                    Text(stringResource(when (change) {
                        ProjectChange.EDITED -> R.string.projects_updated
                        ProjectChange.COPIED -> R.string.projects_copied
                        ProjectChange.REMOVED -> R.string.projects_deleted
                    }))
                }
            }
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
                            TextButton(onClick = { onDialogOpen(); dialog = ProjectDialog.Edit(project) }, enabled = !state.busy && !state.loading) {
                                Text(stringResource(R.string.projects_edit))
                            }
                            TextButton(onClick = { onDialogOpen(); dialog = ProjectDialog.Duplicate(project) }, enabled = !state.busy && !state.loading) {
                                Text(stringResource(R.string.projects_duplicate))
                            }
                            TextButton(onClick = { onDialogOpen(); dialog = ProjectDialog.Delete(project) }, enabled = !state.busy && !state.loading) {
                                Text(stringResource(R.string.projects_delete))
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface ProjectDialog {
    val project: CustomerProject
    data class Edit(override val project: CustomerProject) : ProjectDialog
    data class Duplicate(override val project: CustomerProject) : ProjectDialog
    data class Delete(override val project: CustomerProject) : ProjectDialog
}

@Composable
private fun ProjectActionDialog(
    mode: ProjectDialog,
    busy: Boolean,
    fresh: Boolean,
    error: ir.iraniyaragh.core.common.AppError?,
    onClose: () -> Unit,
    onReload: () -> Unit,
    onEdit: (CustomerProject, String, List<ProjectQuantity>) -> Unit,
    onDuplicate: (CustomerProject, String) -> Unit,
    onRemove: (CustomerProject) -> Unit,
) {
    val project = mode.project
    val currentTitle = if (mode is ProjectDialog.Duplicate) stringResource(R.string.projects_copy_title, project.title.take(90)) else project.title
    var title by remember(mode) { mutableStateOf(currentTitle) }
    var selected by remember(mode) { mutableStateOf(project.items.associate { it.variantId to it.quantity }) }
    val reloadNeeded = !fresh || error?.code in setOf("STALE_VERSION", "PROJECT_REVIEW_STATE")
    val buttonText = when (mode) {
        is ProjectDialog.Edit -> R.string.projects_edit_save
        is ProjectDialog.Duplicate -> R.string.projects_duplicate
        is ProjectDialog.Delete -> R.string.projects_delete
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(stringResource(buttonText)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(designScale().spaceSm)) {
                if (reloadNeeded) item {
                    Text(stringResource(R.string.projects_refresh_needed))
                    TextButton(onClick = { onClose(); onReload() }, enabled = !busy) {
                        Text(stringResource(R.string.projects_reload))
                    }
                } else if (error != null) item {
                    Text(errorLabel(error, stringResource(R.string.projects_action_error)), color = MaterialTheme.colorScheme.error)
                }
                if (mode is ProjectDialog.Delete) {
                    item { Text(stringResource(R.string.projects_delete_confirm, project.title)) }
                } else {
                    item {
                        OutlinedTextField(
                            title, { if (it.length <= 100) title = it }, singleLine = true,
                            label = { Text(stringResource(R.string.projects_title_hint)) }, enabled = !busy && !reloadNeeded,
                        )
                    }
                    if (mode is ProjectDialog.Edit) items(project.items.filter { it.variantId in selected }, key = { it.variantId }) { row ->
                        val quantity = selected[row.variantId] ?: 1
                        Column {
                            Text("${row.title} × ${Persian.formatNumber(quantity.toLong())}")
                            TextButton(
                                onClick = { selected = selected + (row.variantId to (quantity + 1)) },
                                enabled = !busy && !reloadNeeded && quantity < 999_999,
                            ) { Text(stringResource(R.string.projects_quantity_more)) }
                            TextButton(
                                onClick = { selected = selected + (row.variantId to (quantity - 1)) },
                                enabled = !busy && !reloadNeeded && quantity > 1,
                            ) { Text(stringResource(R.string.projects_quantity_less)) }
                            TextButton(
                                onClick = { selected = selected - row.variantId },
                                enabled = !busy && !reloadNeeded,
                            ) { Text(stringResource(R.string.projects_remove_item)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && !reloadNeeded && (mode is ProjectDialog.Delete || title.isNotBlank()),
                onClick = {
                    when (mode) {
                        is ProjectDialog.Edit -> onEdit(project, title, selected.map { ProjectQuantity(it.key, it.value) })
                        is ProjectDialog.Duplicate -> onDuplicate(project, title)
                        is ProjectDialog.Delete -> onRemove(project)
                    }
                },
            ) { Text(stringResource(buttonText)) }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !busy) { Text(stringResource(R.string.projects_cancel)) }
        },
    )
}
