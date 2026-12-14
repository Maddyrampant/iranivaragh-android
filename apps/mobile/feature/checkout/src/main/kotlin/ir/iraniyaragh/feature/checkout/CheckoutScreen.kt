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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import ir.iraniyaragh.core.model.checkoutDisplayQuote
import java.time.Instant
import kotlinx.coroutines.delay
import androidx.compose.material3.TextButton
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
        onProvince = viewModel::selectProvince,
        onCity = viewModel::selectCity,
        onReloadDestinations = viewModel::loadDestinations,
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
    onProvince: (String) -> Unit,
    onCity: (String) -> Unit,
    onReloadDestinations: () -> Unit,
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
    var quoteClock by remember(state.preview) { mutableStateOf(Instant.now()) }
    LaunchedEffect(state.preview) {
        val expirations = state.preview?.shipping.orEmpty().mapNotNull {
            runCatching { Instant.parse(it.expiresAt) }.getOrNull()
        }
        while (true) {
            val now = Instant.now()
            quoteClock = now
            val next = expirations.filter { it.isAfter(now) }.minOrNull() ?: break
            delay(java.time.Duration.between(now, next).toMillis().coerceIn(1, 60_000))
        }
    }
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
                    if (state.destinationsLoading) LoadingRow()
                    state.destinationsError?.let {
                        ErrorRow(
                            message = errorLabel(it, stringResource(R.string.checkout_destinations_error)),
                            onRetry = onReloadDestinations,
                        )
                    }
                    DestinationPicker(
                        label = stringResource(R.string.checkout_province),
                        selected = state.province?.name,
                        options = state.geography?.provinces.orEmpty().map { it.id to it.name },
                        enabled = !busy && !state.destinationsLoading,
                        onSelect = onProvince,
                    )
                    DestinationPicker(
                        label = stringResource(R.string.checkout_city),
                        selected = state.city?.name,
                        options = state.province?.cities.orEmpty().map { city ->
                            city.id to if (city.county.isNullOrBlank()) city.name else "${city.name} (${city.county})"
                        },
                        enabled = !busy && !state.destinationsLoading,
                        onSelect = onCity,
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
                                if (!busy && state.destination != null) onPreview()
                            },
                        ),
                        enabled = !busy,
                    )
                    Button(
                        onClick = onPreview,
                        enabled = !busy && state.destination != null,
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
                                val price = checkoutDisplayQuote(preview.cart, quote, quoteClock)
                                if (price == null) {
                                    Text(stringResource(R.string.checkout_quote_changed))
                                } else {
                                    PriceText(amount = price.shippingAfterDiscount)
                                    if (price.shippingDiscount.signum() > 0) {
                                        Text(stringResource(R.string.checkout_shipping_discount))
                                        PriceText(amount = price.shippingDiscount)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val preview = state.preview
        val selectedQuote = preview?.shipping?.firstOrNull { it.quoteId == state.selectedQuoteId }
        val quoteDisplay = if (preview == null || selectedQuote == null) null
            else checkoutDisplayQuote(preview.cart, selectedQuote, quoteClock)
        if (preview != null && selectedQuote != null && quoteDisplay == null) {
            TextButton(onClick = onPreview, enabled = !busy) { Text(stringResource(R.string.checkout_preview)) }
        }
        if (quoteDisplay != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(scale.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(scale.spaceXs),
                ) {
                    Text(stringResource(R.string.checkout_total), style = MaterialTheme.typography.titleMedium)
                    PriceText(amount = quoteDisplay.payable, emphasized = true)
                    if (quoteDisplay.itemsDiscount.signum() > 0) {
                        Text(stringResource(R.string.checkout_items_discount))
                        PriceText(amount = quoteDisplay.itemsDiscount)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.checkout_back))
            }
            Button(
                onClick = onPlaceOrder,
                enabled = quoteDisplay != null && !busy,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.checkout_place_order))
            }
        }
    }
}

@Composable
private fun DestinationPicker(
    label: String,
    selected: String?,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled && options.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (selected == null) label else "$label: $selected")
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    expanded = false
                    onSelect(id)
                })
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
