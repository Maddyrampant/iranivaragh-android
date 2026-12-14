package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.TradeQuickStatus

@Composable
fun TradeQuickOrderRoute(onTradeAccount: () -> Unit, onOpenCart: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: TradeQuickOrderViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val identity by viewModel.identity.collectAsStateWithLifecycle()
    val view = if (state.identity == identity) state else TradeQuickUiState(identity = identity, busy = identity != null)
    val scale = designScale()
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        item { SectionHeader(title = stringResource(R.string.trade_quick_title)) }
        if (view.busy) item { LoadingRow() }
        if (!view.approved) {
            item {
                if (!view.busy) Text(stringResource(R.string.trade_quick_requires_approved))
                if (view.error != null) {
                    ErrorRow(errorLabel(view.error, stringResource(R.string.trade_error)), viewModel::loadTrade)
                }
                OutlinedButton(onClick = onTradeAccount, enabled = !view.busy) {
                    Text(stringResource(R.string.trade_title))
                }
            }
        } else {
            if (view.added) {
                item {
                    Text(stringResource(R.string.trade_quick_added))
                    Button(onClick = onOpenCart) { Text(stringResource(R.string.projects_open_cart)) }
                }
            } else {
                item { Text(stringResource(R.string.trade_quick_note)) }
                if (!view.ambiguousAdd) {
                    items(view.drafts, key = { it.id }) { row ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(scale.spaceMd), verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                                OutlinedTextField(
                                    row.sku, { viewModel.onSku(row.id, it) }, modifier = Modifier.fillMaxWidth(),
                                    singleLine = true, enabled = view.canEdit, label = { Text(stringResource(R.string.trade_quick_sku)) },
                                )
                                OutlinedTextField(
                                    row.quantity, { viewModel.onQuantity(row.id, it) }, modifier = Modifier.fillMaxWidth(),
                                    singleLine = true, enabled = view.canEdit, label = { Text(stringResource(R.string.trade_quick_quantity)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                if (view.drafts.size > 1) TextButton(onClick = { viewModel.removeRow(row.id) }, enabled = view.canEdit) {
                                    Text(stringResource(R.string.trade_quick_remove_line))
                                }
                            }
                        }
                    }
                    item {
                        OutlinedButton(onClick = viewModel::addRow, enabled = view.canEdit && view.drafts.size < 100) {
                            Text(stringResource(R.string.trade_quick_more))
                        }
                        Button(onClick = viewModel::preview, enabled = view.canEdit) {
                            Text(stringResource(R.string.trade_quick_preview))
                        }
                    }
                }
                view.error?.let { error ->
                    item {
                        val message = when {
                            error.code == "QUOTE_CHANGED" -> stringResource(R.string.trade_quick_stale)
                            error.code == "TRADE_REVIEW_PENDING" || view.ambiguousAdd -> stringResource(R.string.trade_quick_pending)
                            error.code == "INVALID_TRADE_QUICK_INPUT" -> stringResource(R.string.trade_quick_invalid)
                            else -> errorLabel(error, stringResource(R.string.trade_error))
                        }
                        Text(message, color = MaterialTheme.colorScheme.error)
                        if (view.ambiguousAdd) TextButton(onClick = onOpenCart) {
                            Text(stringResource(R.string.projects_open_cart))
                        }
                    }
                }
                view.preview?.let { quote ->
                    items(quote.lines, key = { it.sku }) { line ->
                        val status = when (line.status) {
                            TradeQuickStatus.READY -> R.string.trade_quick_ready
                            TradeQuickStatus.SKU_UNAVAILABLE -> R.string.trade_quick_unavailable
                            TradeQuickStatus.INSUFFICIENT_STOCK -> R.string.trade_quick_low_stock
                            TradeQuickStatus.CART_QUANTITY_LIMIT -> R.string.trade_quick_cart_limit
                        }
                        Column {
                            Text("${line.sku} × ${Persian.formatNumber(line.quantity.toLong())}")
                            Text(stringResource(status))
                            line.available?.let {
                                Text(stringResource(R.string.trade_quick_available, Persian.formatNumber(it.toLong())))
                            }
                            line.projectedLineTotal?.let { money ->
                                Text(stringResource(R.string.trade_quick_line_total, MoneyFormatter.toman(money.amount)))
                            }
                        }
                    }
                    if (quote.canAdd) item {
                        quote.cartPayable?.let { money ->
                            Text(stringResource(R.string.trade_quick_payable, MoneyFormatter.toman(money.amount)))
                        }
                        Button(onClick = viewModel::add, enabled = !view.busy) {
                            Text(stringResource(if (view.ambiguousAdd) R.string.trade_quick_retry else R.string.trade_quick_commit))
                        }
                    }
                }
            }
        }
    }
}
