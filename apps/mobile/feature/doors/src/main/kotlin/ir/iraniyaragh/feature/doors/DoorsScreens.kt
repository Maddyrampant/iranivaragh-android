package ir.iraniyaragh.feature.doors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.DoorAttachmentDownload
import ir.iraniyaragh.core.model.DoorAttachmentPolicy
import ir.iraniyaragh.core.model.DoorOrderDetail
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.math.BigInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DoorDesignerRoute(
    onOrderClick: (String) -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: DoorDesignerViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    DoorDesignerScreen(
        state = state,
        onReload = viewModel::load,
        onSelectModel = viewModel::selectModel,
        onWidth = viewModel::setWidth,
        onHeight = viewModel::setHeight,
        onQuantity = viewModel::setQuantity,
        onNotes = viewModel::setNotes,
        onMaterial = viewModel::selectMaterial,
        onProfileColor = viewModel::setProfileColor,
        onHandleModel = viewModel::setHandleModel,
        onHandleSide = viewModel::setHandleSide,
        onHingeSide = viewModel::setHingeSide,
        onDrillingMode = viewModel::setDrillingMode,
        onPreview = viewModel::preview,
        onCreate = viewModel::create,
        onCreateDraft = viewModel::createDraft,
        onOrderClick = onOrderClick,
        onOrdersClick = onOrdersClick,
        onDismissMessage = viewModel::dismissMessage,
        modifier = modifier,
    )
}

@Composable
fun DoorOrdersRoute(
    onOrderClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: DoorOrdersViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    DoorOrdersScreen(
        state = state,
        onOrderClick = onOrderClick,
        onReload = viewModel::load,
        modifier = modifier,
    )
}

@Composable
fun DoorOrderDetailRoute(
    orderId: String,
    modifier: Modifier = Modifier,
) {
    val viewModel: DoorOrdersViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(orderId) { viewModel.loadDetail(orderId) }
    val cancelReasonDefault = stringResource(R.string.doors_cancel_reason_default)
    val attachmentScope = rememberCoroutineScope()
    val attachmentInvalid = stringResource(R.string.doors_attachment_invalid)
    val pickAttachment = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        attachmentScope.launch {
            val picked = try {
                withContext(Dispatchers.IO) {
                    val mime = DoorAttachmentPolicy.mimeType(context.contentResolver.getType(uri)) ?: return@withContext null
                    val name = queryDisplayName(context, uri) ?: "attachment"
                    val bytes = context.contentResolver.openInputStream(uri)
                        ?.use(DoorAttachmentPolicy::readBytes) ?: return@withContext null
                    PickedDoorAttachment(name, mime, bytes)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
            if (picked == null) {
                Toast.makeText(context, attachmentInvalid, Toast.LENGTH_LONG).show()
            } else if (viewModel.state.value.detail?.id == orderId) {
                viewModel.uploadAttachment(orderId, picked.name, picked.mime, picked.bytes)
            }
        }
    }
    LaunchedEffect(state.attachmentDownload) {
        val artifact = state.attachmentDownload ?: return@LaunchedEffect
        openDoorAttachment(context, artifact)
        viewModel.consumeAttachmentDownload()
    }
    DoorOrderDetailScreen(
        state = state,
        onSubmit = { detail -> viewModel.submit(detail.id, detail.version) },
        onAccept = { detail -> viewModel.accept(detail.id, detail.version) },
        onPay = { detail -> viewModel.pay(detail.id) },
        onCancel = { detail ->
            val reason = state.message.ifBlank { cancelReasonDefault }
            viewModel.cancel(detail.id, detail.version, reason)
        },
        onMessage = { detail -> viewModel.sendMessage(detail.id) },
        onMessageChange = viewModel::setMessage,
        onPickAttachment = { pickAttachment.launch(DoorAttachmentPolicy.mimeTypes.toTypedArray()) },
        onOpenAttachment = { detail, attachment -> viewModel.downloadAttachment(detail.id, attachment.id, attachment.filename) },
        onReload = { viewModel.loadDetail(orderId) },
        onRetryMessage = { viewModel.sendMessage(orderId) },
        onDismissNotice = viewModel::dismissNotice,
        modifier = modifier,
    )
}

@Composable
fun DoorDesignerScreen(
    state: DoorDesignerUiState,
    onReload: () -> Unit,
    onSelectModel: (String) -> Unit,
    onWidth: (String) -> Unit,
    onHeight: (String) -> Unit,
    onQuantity: (String) -> Unit,
    onNotes: (String) -> Unit,
    onMaterial: (String, String) -> Unit,
    onProfileColor: (String) -> Unit,
    onHandleModel: (String) -> Unit,
    onHandleSide: (String) -> Unit,
    onHingeSide: (String) -> Unit,
    onDrillingMode: (String) -> Unit,
    onPreview: () -> Unit,
    onCreate: () -> Unit,
    onCreateDraft: () -> Unit,
    onOrderClick: (String) -> Unit,
    onOrdersClick: () -> Unit,
    onDismissMessage: () -> Unit,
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
        Text(stringResource(R.string.doors_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(onClick = onOrdersClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.doors_orders))
        }
        if (state.isLoading) LoadingRow()
        state.error?.let { error ->
            ErrorRow(
                message = state.errorLabelKey?.let { stringResource(it) }
                    ?: errorLabel(error, stringResource(R.string.doors_error)),
                onRetry = onReload,
            )
        }
        state.messageKey?.let { key ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(scale.spaceMd)) {
                    Text(stringResource(key))
                    OutlinedButton(onClick = onDismissMessage) { Text(stringResource(R.string.doors_ok)) }
                }
            }
        }
        state.createdOrderId?.let { id ->
            Button(onClick = { onOrderClick(id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.doors_order, Persian.toPersianDigits(id)))
            }
        }
        when {
            state.visibility == false -> EmptyState(title = stringResource(R.string.doors_disabled))
            state.catalog == null && !state.isLoading && state.error == null -> EmptyState(
                title = stringResource(R.string.doors_catalog_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
            state.catalog != null -> {
                val catalog = state.catalog
                SectionHeader(title = stringResource(R.string.doors_model))
                catalog.models.forEach { model ->
                    OutlinedButton(
                        onClick = { onSelectModel(model.id) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isActing,
                    ) {
                        Text(model.title)
                    }
                }
                val model = catalog.models.firstOrNull { it.id == state.modelId }
                model?.technical?.let { technical ->
                    Text(
                        stringResource(
                            R.string.doors_dimensions_range,
                            Persian.toPersianDigits(technical.minWidthMm.toString()),
                            Persian.toPersianDigits(technical.maxWidthMm.toString()),
                            Persian.toPersianDigits(technical.minHeightMm.toString()),
                            Persian.toPersianDigits(technical.maxHeightMm.toString()),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(scale.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
                    ) {
                        SectionHeader(title = stringResource(R.string.doors_dimensions))
                        DoorField(
                            label = stringResource(R.string.doors_width),
                            value = state.width,
                            onChange = onWidth,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_height),
                            value = state.height,
                            onChange = onHeight,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_quantity),
                            value = state.quantity,
                            onChange = onQuantity,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_notes),
                            value = state.notes,
                            onChange = onNotes,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            singleLine = false,
                            enabled = !state.isActing,
                        )
                    }
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(scale.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
                    ) {
                        SectionHeader(title = stringResource(R.string.doors_materials))
                        model?.slots?.forEach { slot ->
                            Text(slot.title, style = MaterialTheme.typography.titleSmall)
                            catalog.materials.filter { it.id in slot.materialIds }.forEach { material ->
                                OutlinedButton(
                                    onClick = { onMaterial(slot.key, material.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !state.isActing,
                                ) {
                                    Text(stringResource(R.string.doors_material, material.title))
                                }
                            }
                        }
                        DoorField(
                            label = stringResource(R.string.doors_profile_color),
                            value = state.profileColor,
                            onChange = onProfileColor,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_handle_model),
                            value = state.handleModel,
                            onChange = onHandleModel,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_handle_side),
                            value = state.handleSide,
                            onChange = onHandleSide,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_hinge_side),
                            value = state.hingeSide,
                            onChange = onHingeSide,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            enabled = !state.isActing,
                        )
                        DoorField(
                            label = stringResource(R.string.doors_drilling_mode),
                            value = state.drillingMode,
                            onChange = onDrillingMode,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    onPreview()
                                },
                            ),
                            enabled = !state.isActing,
                        )
                    }
                }
                state.quote?.let { quote ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                        ) {
                            Text(stringResource(R.string.doors_quote_total), style = MaterialTheme.typography.titleSmall)
                            amount(quote.total)?.let { PriceText(amount = it, emphasized = true) }
                            if (quote.reasons.isNotEmpty()) {
                                Text(stringResource(R.string.doors_quote_reasons, Persian.toPersianDigits(quote.reasons.joinToString("، "))))
                            }
                            quote.adjustments.forEach { (title, value) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(title)
                                    amount(value)?.let { PriceText(amount = it) }
                                        ?: Text(Persian.toPersianDigits(value))
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                    OutlinedButton(onClick = onPreview, modifier = Modifier.weight(1f), enabled = !state.isActing) {
                        Text(stringResource(R.string.doors_preview))
                    }
                    OutlinedButton(onClick = onCreateDraft, modifier = Modifier.weight(1f), enabled = !state.isActing) {
                        Text(stringResource(R.string.doors_create_draft))
                    }
                    Button(onClick = onCreate, modifier = Modifier.weight(1f), enabled = !state.isActing) {
                        Text(stringResource(R.string.doors_create))
                    }
                }
            }
        }
    }
}

@Composable
fun DoorOrdersScreen(
    state: DoorOrdersUiState,
    onOrderClick: (String) -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.doors_orders), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let { error ->
            ErrorRow(
                message = state.errorLabelKey?.let { stringResource(it) }
                    ?: errorLabel(error, stringResource(R.string.doors_error)),
                onRetry = onReload,
            )
        }
        val items = state.items
        if (items.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.doors_orders_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                items(state.items, key = { it.id }) { order ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                        ) {
                            Text(stringResource(R.string.doors_order, Persian.toPersianDigits(order.number)))
                            Text(stringResource(R.string.doors_order_status, Persian.toPersianDigits(order.status)))
                            Text(stringResource(R.string.doors_financial_status, Persian.toPersianDigits(order.financialStatus)))
                            Button(onClick = { onOrderClick(order.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.doors_order_open))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DoorOrderDetailScreen(
    state: DoorOrdersUiState,
    onSubmit: (DoorOrderDetail) -> Unit,
    onAccept: (DoorOrderDetail) -> Unit,
    onPay: (DoorOrderDetail) -> Unit,
    onCancel: (DoorOrderDetail) -> Unit,
    onMessage: (DoorOrderDetail) -> Unit,
    onMessageChange: (String) -> Unit,
    onPickAttachment: () -> Unit,
    onOpenAttachment: (DoorOrderDetail, ir.iraniyaragh.core.model.DoorAttachment) -> Unit,
    onReload: () -> Unit,
    onRetryMessage: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        if (state.isLoading || state.isActing) LoadingRow()
        state.error?.let { error ->
            ErrorRow(
                message = state.errorLabelKey?.let { stringResource(it) }
                    ?: errorLabel(error, stringResource(R.string.doors_error)),
                onRetry = if (state.errorLabelKey != null) onRetryMessage else onReload,
            )
        }
        state.noticeKey?.let { key ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(scale.spaceMd)) {
                    Text(stringResource(key))
                    OutlinedButton(onClick = onDismissNotice) { Text(stringResource(R.string.doors_ok)) }
                }
            }
        }
        val detail = state.detail
        if (detail == null) {
            if (!state.isLoading && state.error == null) {
                EmptyState(
                    title = stringResource(R.string.doors_orders_empty),
                    actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                    onAction = onReload,
                )
            }
        } else {
            Text(stringResource(R.string.doors_order, Persian.toPersianDigits(detail.number)), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.doors_order_status, Persian.toPersianDigits(detail.status)))
            Text(stringResource(R.string.doors_order_version, detail.version))
            Text(stringResource(R.string.doors_financial_status, Persian.toPersianDigits(detail.financialStatus)))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.doors_paid))
                amount(detail.paid)?.let { PriceText(amount = it) }
            }
            detail.remaining?.let { remaining ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.doors_remaining))
                    amount(remaining)?.let { PriceText(amount = it) }
                }
            }
            detail.quoteTotal?.let { total ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.doors_quote_total))
                    amount(total)?.let { PriceText(amount = it) }
                }
            }
            SectionHeader(title = stringResource(R.string.doors_dimensions))
            detail.items.forEach { item ->
                Text(
                    stringResource(
                        R.string.doors_item_summary,
                        Persian.toPersianDigits(item.modelId),
                        Persian.toPersianDigits(item.widthMm.toString()),
                        Persian.toPersianDigits(item.heightMm.toString()),
                        Persian.toPersianDigits(item.quantity.toString()),
                    ),
                )
            }
            if (detail.records.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.doors_records))
                detail.records.forEach { record ->
                    Text("${record.action}: ${record.message}", style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedTextField(
                value = state.message,
                onValueChange = onMessageChange,
                label = { Text(stringResource(R.string.doors_message_field)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                enabled = !state.isActing,
            )
            OutlinedButton(
                onClick = { onMessage(detail) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isActing,
            ) {
                Text(stringResource(R.string.doors_send_message))
            }
            SectionHeader(title = stringResource(R.string.doors_attachments))
            OutlinedButton(
                onClick = onPickAttachment,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isActing && !state.isUploadingAttachment && detail.status !in setOf("COMPLETED", "CANCELLED"),
            ) {
                Text(stringResource(if (state.isUploadingAttachment) R.string.doors_attachment_uploading else R.string.doors_attachment_pick))
            }
            if (detail.attachments.isEmpty()) {
                Text(stringResource(R.string.doors_attachment_empty), style = MaterialTheme.typography.bodySmall)
            } else {
                detail.attachments.forEach { attachment ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceSm),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                        ) {
                            Text(attachment.filename, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(
                                    R.string.doors_attachment_meta,
                                    attachment.mime,
                                    Persian.toPersianDigits(attachment.bytes.toString()),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            OutlinedButton(
                                onClick = { onOpenAttachment(detail, attachment) },
                                enabled = !state.isActing && state.downloadingAttachmentId != attachment.id,
                            ) {
                                Text(stringResource(R.string.doors_attachment_open))
                            }
                        }
                    }
                }
            }
            if (detail.status == "DRAFT") {
                Button(onClick = { onSubmit(detail) }, modifier = Modifier.fillMaxWidth(), enabled = !state.isActing) {
                    Text(stringResource(R.string.doors_submit))
                }
            }
            if (detail.status == "PENDING_QUOTE_APPROVAL") {
                Button(onClick = { onAccept(detail) }, modifier = Modifier.fillMaxWidth(), enabled = !state.isActing) {
                    Text(stringResource(R.string.doors_accept))
                }
            }
            if (detail.status == "AWAITING_DEPOSIT" || detail.status == "AWAITING_SETTLEMENT") {
                Button(onClick = { onPay(detail) }, modifier = Modifier.fillMaxWidth(), enabled = !state.isActing) {
                    Text(stringResource(R.string.doors_pay))
                }
            }
            if (detail.status != "COMPLETED" && detail.status != "CANCELLED") {
                OutlinedButton(
                    onClick = { onCancel(detail) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isActing,
                ) {
                    Text(stringResource(R.string.doors_cancel))
                }
            }
        }
    }
}

@Composable
private fun DoorField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    singleLine: Boolean = true,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
    )
}

private fun amount(value: String?): BigInteger? = value?.toBigIntegerOrNull()

private data class PickedDoorAttachment(val name: String, val mime: String, val bytes: ByteArray)

private fun queryDisplayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (!cursor.moveToFirst() || index < 0) null else cursor.getString(index)
    }

private fun openDoorAttachment(context: Context, artifact: DoorAttachmentDownload) {
    try {
        val dir = File(context.cacheDir, "door-attachments").apply { mkdirs() }
        dir.listFiles()?.forEach { file ->
            if (file.isFile && System.currentTimeMillis() - file.lastModified() > 24 * 60 * 60 * 1000L) {
                file.delete()
            }
        }
        val safeName = artifact.fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .filter { it.code >= 32 && it.code != 127 && it != '/' && it != '\\' }
            .ifBlank { "door-attachment" }
        val file = File(dir, "${artifact.orderId}-${artifact.attachmentId}-$safeName")
        file.writeBytes(artifact.bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, artifact.mime.ifBlank { "application/octet-stream" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, context.getString(R.string.doors_attachment_open))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (_: Throwable) {
        Toast.makeText(context, context.getString(R.string.doors_attachment_open_failed), Toast.LENGTH_LONG).show()
    }
}
