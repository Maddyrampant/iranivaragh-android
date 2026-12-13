package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.model.CommerceAlertDestination
import ir.iraniyaragh.core.model.commerceDestination
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import java.math.BigInteger

@Composable
fun AccountServicesRoute(
    onNotificationsClick: () -> Unit,
    onCreditClick: () -> Unit,
    onLoyaltyClick: () -> Unit,
    onProjectsClick: () -> Unit,
    onTradeClick: () -> Unit,
    onInvoicesClick: () -> Unit,
    onDoorsClick: () -> Unit,
    onBlogClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SupportViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountServicesScreen(
        state = state,
        onReload = viewModel::load,
        onNotificationsClick = onNotificationsClick,
        onCreditClick = onCreditClick,
        onLoyaltyClick = onLoyaltyClick,
        onProjectsClick = onProjectsClick,
        onTradeClick = onTradeClick,
        onInvoicesClick = onInvoicesClick,
        onDoorsClick = onDoorsClick,
        onBlogClick = onBlogClick,
        modifier = modifier,
    )
}

@Composable
fun NotificationsRoute(
    modifier: Modifier = Modifier,
    onOpenCommerceAlert: (CommerceAlertDestination) -> Unit = {},
    onSignIn: () -> Unit = {},
) {
    val viewModel: NotificationsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    if (identity == null) {
        val scale = designScale()
        Column(modifier.padding(scale.contentPadding), verticalArrangement = Arrangement.spacedBy(scale.spaceMd)) {
            Text(stringResource(R.string.notifications_sign_in_hint))
            Button(onClick = onSignIn) { Text(stringResource(R.string.loyalty_sign_in)) }
        }
        return
    }
    val visible = if (state.identity == identity) state else NotificationsUiState(identity = identity, isLoading = true)
    NotificationsScreen(
        state = visible,
        onReload = viewModel::load,
        onMarkAllRead = viewModel::markAllRead,
        onSetRead = viewModel::setRead,
        onLoadMore = viewModel::loadMore,
        modifier = modifier,
        onOpenCommerceAlert = onOpenCommerceAlert,
        inboxSettings = {
            CartCommerceReminderControls()
            InboxCampaignConsentControls()
        },
    )
}

@Composable
fun CreditRoute(modifier: Modifier = Modifier) {
    val viewModel: CreditViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CreditScreen(
        state = state,
        onReload = viewModel::load,
        onReturns = viewModel::loadReturns,
        modifier = modifier,
    )
}

@Composable
fun InvoicesRoute(
    onInvoiceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: InvoicesViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    InvoicesScreen(
        state = state,
        onReload = viewModel::load,
        onInvoiceClick = onInvoiceClick,
        modifier = modifier,
    )
}

@Composable
fun InvoiceDetailRoute(
    invoiceId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: InvoicesViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val chooserTitle = stringResource(R.string.invoices_open_pdf)
    LaunchedEffect(invoiceId) {
        viewModel.loadDetail(invoiceId)
        viewModel.refreshPdf(invoiceId)
    }
    LaunchedEffect(state.pdfArtifact?.sha256, state.pdfArtifact?.documentId) {
        val artifact = state.pdfArtifact ?: return@LaunchedEffect
        val dir = java.io.File(context.cacheDir, "invoice-pdfs").apply { mkdirs() }
        val file = java.io.File(dir, artifact.fileName)
        file.writeBytes(artifact.bytes)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = android.content.Intent.createChooser(viewIntent, chooserTitle).apply {
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(chooser) }
        viewModel.consumePdfArtifact()
    }
    InvoiceDetailScreen(
        state = state,
        onReload = {
            viewModel.loadDetail(invoiceId)
            viewModel.refreshPdf(invoiceId)
        },
        onRequestPdf = { viewModel.requestAndDownloadPdf(invoiceId, state.detail?.number ?: invoiceId) },
        onRefreshPdf = { viewModel.refreshPdf(invoiceId) },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun AccountServicesScreen(
    state: SupportUiState,
    onReload: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCreditClick: () -> Unit,
    onLoyaltyClick: () -> Unit,
    onProjectsClick: () -> Unit,
    onTradeClick: () -> Unit,
    onInvoicesClick: () -> Unit,
    onDoorsClick: () -> Unit,
    onBlogClick: () -> Unit,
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
        Text(stringResource(R.string.account_services_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.account_error)),
                onRetry = onReload,
            )
        }
        val config = state.config
        if (config != null) {
            SectionHeader(title = stringResource(R.string.support_contacts))
            if (config.links.isEmpty()) {
                Text(stringResource(R.string.support_empty))
            } else {
                config.links.forEach { link ->
                    Text("${link.label}: ${link.value}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                if (config.helperEnabled) stringResource(R.string.support_helper_active) else stringResource(R.string.support_helper_inactive),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                if (config.returnsEnabled) stringResource(R.string.support_returns_active) else stringResource(R.string.support_returns_inactive),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (!state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.support_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        }
        Button(onClick = onNotificationsClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.account_notifications))
        }
        OutlinedButton(onClick = onCreditClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.account_credit))
        }
        OutlinedButton(onClick = onLoyaltyClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.loyalty_title))
        }
        OutlinedButton(onClick = onProjectsClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.projects_title))
        }
        OutlinedButton(onClick = onTradeClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.trade_title))
        }
        OutlinedButton(onClick = onInvoicesClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.account_invoices))
        }
        OutlinedButton(onClick = onDoorsClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.account_custom_doors))
        }
        OutlinedButton(onClick = onBlogClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.account_blog))
        }
    }
}

@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    onReload: () -> Unit,
    onMarkAllRead: () -> Unit,
    onSetRead: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenCommerceAlert: (CommerceAlertDestination) -> Unit = {},
    inboxSettings: @Composable () -> Unit = {},
    onLoadMore: () -> Unit = {},
) {
    val scale = designScale()
    Column(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.notifications_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.notifications_unread, state.unreadCount))
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.account_error)),
                onRetry = onReload,
            )
        }
        Button(
            onClick = onMarkAllRead,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.unreadCount > 0 && !state.isLoading && !state.isActing,
        ) {
            Text(stringResource(R.string.notifications_mark_all))
        }
        inboxSettings()
        val items = state.page?.items.orEmpty()
        if (items.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.notifications_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                items(items, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.body)
                            item.commerceDestination()?.let { destination ->
                                OutlinedButton(onClick = {
                                    if (!item.read) onSetRead(item.id, true)
                                    onOpenCommerceAlert(destination)
                                }) {
                                    Text(stringResource(R.string.alert_open_related))
                                }
                            }
                            Text(Persian.toPersianDigits(item.createdAt), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(
                                onClick = { onSetRead(item.id, !item.read) },
                                enabled = !state.isActing && !state.isLoading,
                            ) {
                                Text(stringResource(if (item.read) R.string.notifications_unread_action else R.string.notifications_read))
                            }
                        }
                    }
                }
                if (state.page?.nextCursor != null) item {
                    OutlinedButton(onClick = onLoadMore, enabled = !state.isLoading && !state.isActing,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.notifications_older))
                    }
                }
            }
        }
    }
}

@Composable
fun CreditScreen(
    state: CreditUiState,
    onReload: () -> Unit,
    onReturns: (String) -> Unit,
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
        Text(stringResource(R.string.credit_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.account_error)),
                onRetry = onReload,
            )
        }
        val account = state.statement?.account
        if (account != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                ) {
                    Text(stringResource(R.string.credit_status, Persian.toPersianDigits(account.status)))
                    Text(stringResource(R.string.credit_outstanding))
                    amount(account.outstanding)?.let { PriceText(amount = it) }
                    Text(stringResource(R.string.credit_available))
                    amount(account.availableCredit)?.let { PriceText(amount = it) }
                    Text(stringResource(R.string.credit_overdue))
                    amount(account.overdue)?.let { PriceText(amount = it) }
                }
            }
        } else if (!state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.credit_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        }
        val documents = state.statement?.documents.orEmpty()
        if (documents.isNotEmpty()) {
            SectionHeader(title = stringResource(R.string.credit_documents))
            documents.forEach { document ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(scale.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                    ) {
                        Text(stringResource(R.string.credit_document, Persian.toPersianDigits(document.kind), Persian.toPersianDigits(document.status)))
                        Text(stringResource(R.string.credit_document_issued, Persian.toPersianDigits(document.issuedAt)))
                        amount(document.outstanding)?.let { PriceText(amount = it) }
                        document.orderId?.let { orderId ->
                            OutlinedButton(onClick = { onReturns(orderId) }) {
                                Text(stringResource(R.string.credit_returns))
                            }
                        }
                    }
                }
            }
        }
        state.returns.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(Persian.toPersianDigits(item.kind), style = MaterialTheme.typography.bodySmall)
                amount(item.refundRemaining)?.let { PriceText(amount = it, emphasized = false) }
            }
        }
    }
}

@Composable
fun InvoicesScreen(
    state: InvoicesUiState,
    onReload: () -> Unit,
    onInvoiceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.invoices_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.account_error)),
                onRetry = onReload,
            )
        }
        val items = state.items
        if (items.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.invoices_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                items(items, key = { it.id }) { invoice ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(scale.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                        ) {
                            Text(Persian.toPersianDigits("${invoice.number} · ${invoice.issuedAt}"))
                            amount(invoice.total)?.let { PriceText(amount = it) }
                            Button(onClick = { onInvoiceClick(invoice.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.invoices_open))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceDetailScreen(
    state: InvoicesUiState,
    onReload: () -> Unit,
    onRequestPdf: () -> Unit,
    onRefreshPdf: () -> Unit,
    onBack: () -> Unit,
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
        Text(stringResource(R.string.invoices_detail), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading || state.isActing) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.account_error)),
                onRetry = onReload,
            )
        }
        state.detail?.let { detail ->
            Text(Persian.toPersianDigits("${detail.number} · ${detail.issuedAt}"))
            Text(detail.sellerName)
            Text(detail.buyerLabel)
            Text(detail.address)
            SectionHeader(title = stringResource(R.string.credit_documents))
            detail.lines.forEach { line ->
                Text("${line.title} × ${Persian.toPersianDigits(line.quantity.toString())}")
            }
            amount(detail.total)?.let { PriceText(amount = it, emphasized = true) }
        }
        state.pdf?.let { Text(stringResource(R.string.invoices_pdf_status, Persian.toPersianDigits(it.status))) }
        state.pdfMessage?.let { Text(stringResource(it)) }

        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.invoices_back))
            }
            OutlinedButton(
                onClick = onRefreshPdf,
                modifier = Modifier.weight(1f),
                enabled = !state.isActing && !state.isDownloadingPdf,
            ) {
                Text(stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry))
            }
            Button(
                onClick = onRequestPdf,
                modifier = Modifier.weight(1f),
                enabled = !state.isActing && !state.isDownloadingPdf,
            ) {
                Text(stringResource(R.string.invoices_request_pdf))
            }
        }
    }
}

private fun amount(value: String): BigInteger? = value.toBigIntegerOrNull()
