package ir.iraniyaragh.feature.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.EmptyState
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.NoticeCard
import ir.iraniyaragh.core.designsystem.PriceText
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel

@Composable
fun CheckoutRoute(
    onOrderCreated: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: CheckoutViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdOrderId) {
        state.createdOrderId?.let { orderId ->
            onOrderCreated(orderId)
            viewModel.consumeCreatedOrder()
        }
    }
    CheckoutScreen(
        state = state,
        onAddressChange = viewModel::onAddressChange,
        onPreview = viewModel::preview,
        onSelectQuote = viewModel::selectQuote,
        onPlaceOrder = viewModel::placeOrder,
        onRetry = viewModel::retry,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun CheckoutScreen(
    state: CheckoutUiState,
    onAddressChange: (AddressField, String) -> Unit,
    onPreview: () -> Unit,
    onSelectQuote: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val focusManager = LocalFocusManager.current
    val busy = state.isLoading || state.isSubmitting
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        Text(stringResource(R.string.checkout_title), style = MaterialTheme.typography.headlineMedium)
        if (busy) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = errorLabel(it, stringResource(R.string.checkout_error)),
                onRetry = onRetry,
            )
        }
        if (state.quoteChanged) {
            NoticeCard(stringResource(R.string.checkout_quote_changed))
        }
        if (state.stockConflict) {
            Text(stringResource(R.string.checkout_stock_conflict), color = MaterialTheme.colorScheme.error)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(scale.spaceSm),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                    Field(
                        label = stringResource(R.string.checkout_province),
                        value = state.provinceCode,
                        onChange = { onAddressChange(AddressField.PROVINCE, it) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        enabled = !busy,
                    )
                    Field(
                        label = stringResource(R.string.checkout_city),
                        value = state.city,
                        onChange = { onAddressChange(AddressField.CITY, it) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        enabled = !busy,
                    )
                    Field(
                        label = stringResource(R.string.checkout_address),
                        value = state.address,
                        onChange = { onAddressChange(AddressField.ADDRESS, it) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        enabled = !busy,
                    )
                    Field(
                        label = stringResource(R.string.checkout_postal_code),
                        value = state.postalCode,
                        onChange = { onAddressChange(AddressField.POSTAL_CODE, it) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        enabled = !busy,
                    )
                    Field(
                        label = stringResource(R.string.checkout_recipient),
                        value = state.recipient,
                        onChange = { onAddressChange(AddressField.RECIPIENT, it) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        enabled = !busy,
                    )
                    Field(
                        label = stringResource(R.string.checkout_mobile),
                        value = state.mobile,
                        onChange = { onAddressChange(AddressField.MOBILE, it) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (!busy) onPreview()
                            },
                        ),
                        enabled = !busy,
                    )
                    Button(
                        onClick = onPreview,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.checkout_preview))
                    }
                }
            }
            state.preview?.let { preview ->
                item {
                    SectionHeader(title = stringResource(R.string.checkout_shipping_method))
                }
                if (preview.shipping.isEmpty()) {
                    item { EmptyState(title = stringResource(R.string.checkout_empty_shipping)) }
                }
                items(preview.shipping, key = { it.quoteId }) { quote ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(scale.spaceSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = state.selectedQuoteId == quote.quoteId,
                                onClick = { onSelectQuote(quote.quoteId) },
                                enabled = !busy,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quote.title, style = MaterialTheme.typography.titleSmall)
                                PriceText(amount = quote.amount.amount)
                            }
                        }
                    }
                }
            }
        }

        val preview = state.preview
        val selectedQuote = preview?.shipping?.firstOrNull { it.quoteId == state.selectedQuoteId }
        if (preview != null && selectedQuote != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                ) {
                    Text(stringResource(R.string.checkout_total), style = MaterialTheme.typography.titleMedium)
                    PriceText(amount = preview.cart.quote.total.amount, emphasized = true)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.checkout_back))
            }
            Button(
                onClick = onPlaceOrder,
                enabled = state.selectedQuoteId != null && !busy,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.checkout_place_order))
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth(),
    )
}
