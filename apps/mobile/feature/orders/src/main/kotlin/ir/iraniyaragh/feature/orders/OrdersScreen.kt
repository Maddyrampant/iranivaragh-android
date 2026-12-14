package ir.iraniyaragh.feature.orders

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.OrderSummary
import ir.iraniyaragh.core.model.PaymentOutcome

@Composable
fun OrdersRoute(
    onOrderClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: OrdersViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    OrdersScreen(
        state = state,
        onReload = viewModel::load,
        onOrderClick = onOrderClick,
        modifier = modifier,
    )
}

@Composable
fun OrderDetailRoute(
    orderId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCart: () -> Unit,
) {
    val viewModel: OrderDetailViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(orderId) { viewModel.load(orderId) }
    OrderDetailScreen(
        state = state,
        onPay = viewModel::pay,
        onCancel = viewModel::cancel,
        onReload = { viewModel.load(orderId) },
        onBack = onBack,
        modifier = modifier,
        onReorder = viewModel::reorder,
        onOpenCart = onOpenCart,
    )
}

@Composable
fun PaymentResultRoute(
    orderId: String,
    onOrderClick: () -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: PaymentResultViewModel = hiltViewModel()
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val owner by viewModel.customer.collectAsStateWithLifecycle()
    LaunchedEffect(orderId, owner) { viewModel.load(orderId) }
    PaymentResultScreen(
        state = if (loaded.owner == owner) loaded else PaymentResultUiState(isLoading = true, owner = owner),
        onReload = { viewModel.load(orderId) },
        onOrderClick = onOrderClick,
        onOrdersClick = onOrdersClick,
        modifier = modifier,
    )
}

@Composable
fun OrdersScreen(
    state: OrdersUiState,
    onReload: () -> Unit,
    onOrderClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.orders_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.orders_error)),
                onRetry = onReload,
            )
        }
        val orders = state.orders?.items.orEmpty()
        if (orders.isEmpty() && !state.isLoading && state.error == null) {
            EmptyState(
                title = stringResource(R.string.orders_empty),
                actionLabel = stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry),
                onAction = onReload,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
            ) {
                items(orders, key = { it.id }) { order -> OrderCard(order, onOrderClick) }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: OrderSummary,
    onClick: (String) -> Unit,
) {
    val scale = designScale()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(scale.spaceMd),
            verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
        ) {
            Text(stringResource(R.string.order_number, Persian.toPersianDigits(order.number)))
            Text(stringResource(R.string.order_status, Persian.toPersianDigits(order.status)))
            Text(stringResource(R.string.order_items_count, Persian.toPersianDigits(order.itemCount.toString())))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.order_total))
                PriceText(amount = order.totals.total.amount)
            }
            Button(onClick = { onClick(order.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.order_open))
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    state: OrderDetailUiState,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    onReload: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onReorder: () -> Unit = {},
    onOpenCart: () -> Unit = {},
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.order_detail_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading || state.isActing) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.order_detail_error)),
                onRetry = onReload,
            )
        }
        state.actionError?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.order_payment_error)),
                onRetry = onPay,
            )
        }
        if (state.cancelled) {
            Text(stringResource(R.string.order_cancelled), color = MaterialTheme.colorScheme.primary)
        }
        state.detail?.let { detail ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                ) {
                    Text(stringResource(R.string.order_number, Persian.toPersianDigits(detail.number)))
                    Text(stringResource(R.string.order_status, Persian.toPersianDigits(detail.status)))
                    detail.latestPaymentStatus?.let {
                        Text(stringResource(R.string.order_payment_status, Persian.toPersianDigits(it)))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.order_total))
                        PriceText(amount = detail.totals.total.amount)
                    }
                    SectionHeader(title = stringResource(R.string.order_items))
                    detail.items.forEach { item ->
                        Text("${item.productTitle} × ${Persian.toPersianDigits(item.quantity.toString())}")
                    }
                }
            }
        }
        if (isEligibleForReorder(state.detail)) {
            Text(stringResource(R.string.order_reorder_terms))
            if (state.reorderConfirmed) {
                Text(stringResource(R.string.order_reorder_confirmed), color = MaterialTheme.colorScheme.primary)
                OutlinedButton(onClick = onOpenCart, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.order_reorder_open_cart))
                }
            } else {
                val needsCartReview = state.reorderError?.code == "REORDER_REVIEW_CART"
                state.reorderError?.let {
                    val message = if (needsCartReview) stringResource(R.string.order_reorder_review_cart)
                    else errorLabel(it, stringResource(R.string.order_reorder_error))
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
                if (needsCartReview) {
                    OutlinedButton(onClick = onOpenCart, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.order_reorder_open_cart))
                    }
                } else {
                    OutlinedButton(
                        onClick = onReorder,
                        enabled = !state.isLoading && !state.isActing && !state.isReordering,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(if (state.isReordering) R.string.order_reorder_pending else R.string.order_reorder))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.order_back))
            }
            OutlinedButton(
                onClick = onCancel,
                enabled = state.detail?.status == "PENDING_PAYMENT" && !state.isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.order_cancel))
            }
            Button(
                onClick = onPay,
                enabled = state.detail?.status == "PENDING_PAYMENT" && !state.isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.order_pay))
            }
        }
    }
}

@Composable
fun PaymentResultScreen(
    state: PaymentResultUiState,
    onReload: () -> Unit,
    onOrderClick: () -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.payment_result_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.payment_result_error)),
                onRetry = onReload,
            )
        }
        state.outcome?.let { outcome ->
            Text(
                text = stringResource(outcome.messageRes()),
                style = MaterialTheme.typography.bodyLarge,
                color = if (outcome is PaymentOutcome.Uncertain) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        Button(onClick = onOrderClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.payment_result_open_order))
        }
        OutlinedButton(onClick = onOrdersClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.payment_result_orders))
        }
    }
}

private fun PaymentOutcome.messageRes(): Int = when (this) {
    is PaymentOutcome.Paid -> R.string.payment_result_paid
    is PaymentOutcome.Replayed -> R.string.payment_result_replayed
    is PaymentOutcome.VerifiedAfterCancellation -> R.string.payment_result_after_cancel
    is PaymentOutcome.NotPaid -> R.string.payment_result_not_paid
    is PaymentOutcome.Uncertain -> R.string.payment_result_uncertain
}
