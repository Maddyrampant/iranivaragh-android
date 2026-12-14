package ir.iraniyaragh.feature.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTokens
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.PriceText

@Composable
fun CartRoute(
    onCheckoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    nativeCouponDraftAvailable: Boolean = false,
) {
    val viewModel: CartViewModel = hiltViewModel()
    LaunchedEffect(nativeCouponDraftAvailable) { viewModel.configureGuestCouponDraft(nativeCouponDraftAvailable) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val customer by viewModel.customerSession.collectAsStateWithLifecycle()
    val state = if (loaded.owner == customer) loaded else CartUiState(isLoading = true, owner = customer)
    val basket = state.cart?.lines.orEmpty().map { PublicEstimateRequest(it.variantId, it.quantity) }
    val canEstimate = (customer != null || state.cart?.promotion?.couponCode == null) &&
        !state.isLoading && !state.isMutating && basket.isNotEmpty()
    var estimateOpen by remember(customer, basket, canEstimate) { mutableStateOf(false) }
    if (estimateOpen && canEstimate) {
        GuestShippingDialog(
            lines = basket,
            loadDestinations = viewModel::deliveryDestinations,
            estimate = viewModel::estimateShipping,
            onDismiss = { estimateOpen = false },
        )
    }
    key(customer) {
        CartScreen(
            state = state,
            onReload = viewModel::load,
            onSetQuantity = viewModel::setQuantity,
            onRemove = viewModel::remove,
            onCouponChange = viewModel::onCouponChange,
            onApplyCoupon = viewModel::applyCoupon,
            onRemoveCoupon = viewModel::removeCoupon,
            onDismissError = viewModel::dismissError,
            onDismissNotice = viewModel::dismissNotice,
            onCheckoutClick = onCheckoutClick,
            modifier = modifier,
            onEstimateShipping = if (canEstimate) ({ estimateOpen = true }) else null,
            customerCanApplyCoupon = customer != null,
            onCouponSignIn = onCheckoutClick,
            onSaveGuestCoupon = viewModel::saveGuestCouponDraft.takeIf { nativeCouponDraftAvailable },
            onClearGuestCoupon = viewModel::clearGuestCouponDraft,
        )
    }
}

@Composable
fun CartScreen(
    state: CartUiState,
    onReload: () -> Unit,
    onSetQuantity: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onCouponChange: (String) -> Unit,
    onApplyCoupon: () -> Unit,
    onRemoveCoupon: () -> Unit,
    onDismissError: () -> Unit,
    onDismissNotice: () -> Unit,
    onCheckoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEstimateShipping: (() -> Unit)? = null,
    customerCanApplyCoupon: Boolean = false,
    onCouponSignIn: () -> Unit = onCheckoutClick,
    onSaveGuestCoupon: (() -> Unit)? = null,
    onClearGuestCoupon: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(IraniyaraghTokens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingMd),
    ) {
        Text(stringResource(R.string.cart_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) LoadingRow()
        state.error?.let {
            ErrorRow(stringResource(R.string.cart_load_error), onDismissError)
        }
        state.notice?.let { notice ->
            val message = when (notice) {
                CartNotice.QuoteChanged -> stringResource(R.string.cart_quote_changed)
                CartNotice.StockConflict -> stringResource(R.string.cart_stock_conflict)
                is CartNotice.MergeWarnings -> stringResource(R.string.cart_merge_warning)
                CartNotice.CouponRejected -> stringResource(R.string.cart_coupon_error)
            }
            ErrorRow(message, onDismissNotice)
        }
        val cart = state.cart
        if (cart == null) {
            if (!state.isLoading) {
                Text(stringResource(R.string.cart_empty), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onReload, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cart_retry))
                }
            }
            return@Column
        }

        val exceedsStock = cart.lines.any { it.quantity > it.available }
        if (exceedsStock) {
            Text(stringResource(R.string.cart_quantity_stock_changed), color = MaterialTheme.colorScheme.error)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingSm),
        ) {
            items(cart.lines, key = { it.variantId }) { line ->
                CartLineRow(
                    title = line.title,
                    sku = line.sku,
                    quantity = line.quantity,
                    available = line.available,
                    price = MoneyFormatter.toman(line.lineTotal.amount, stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman)),
                    enabled = !state.isMutating && !state.isLoading,
                    decreaseLabel = stringResource(R.string.cart_decrease),
                    increaseLabel = stringResource(R.string.cart_increase),
                    removeLabel = stringResource(R.string.cart_remove),
                    onSetQuantity = { onSetQuantity(line.variantId, it) },
                    onIncrease = { onSetQuantity(line.variantId, line.quantity + 1) },
                    onDecrease = { onSetQuantity(line.variantId, line.quantity - 1) },
                    onRemove = { onRemove(line.variantId) },
                )
            }
            if (onEstimateShipping != null) {
                item {
                    OutlinedButton(onClick = onEstimateShipping, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.cart_check_shipping))
                    }
                }
            }
            if (cart.lines.isNotEmpty()) item {
                CartCouponSection(
                    signedIn = customerCanApplyCoupon,
                    busy = state.isLoading || state.isMutating,
                    input = state.couponCode,
                    activeCode = cart.promotion?.takeIf { it.couponError == null }?.couponCode,
                    inputError = state.couponInputError,
                    onInput = onCouponChange,
                    onApply = onApplyCoupon,
                    onRemove = onRemoveCoupon,
                    onSignIn = onCouponSignIn,
                    guestDraft = state.guestCouponDraft,
                    onSaveGuestCoupon = onSaveGuestCoupon,
                    onClearGuestCoupon = onClearGuestCoupon,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(IraniyaraghTokens.SpacingMd),
                verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingXs),
            ) {
                TotalRow(stringResource(R.string.cart_subtotal), cart.quote.subtotal.amount)
                TotalRow(stringResource(R.string.cart_shipping), cart.quote.shipping.amount)
                TotalRow(stringResource(R.string.cart_total), cart.quote.total.amount)
            }
        }
        Button(
            onClick = onCheckoutClick,
            enabled = cart.lines.isNotEmpty() && !state.isMutating && !state.isLoading && !exceedsStock,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.cart_checkout))
        }
    }
}

@Composable
fun CartCouponSection(
    signedIn: Boolean,
    busy: Boolean,
    input: String,
    activeCode: String?,
    inputError: CouponInputError?,
    onInput: (String) -> Unit,
    onApply: () -> Unit,
    onRemove: () -> Unit,
    onSignIn: () -> Unit,
    guestDraft: String? = null,
    onSaveGuestCoupon: (() -> Unit)? = null,
    onClearGuestCoupon: () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingXs)) {
        if (!signedIn) {
            Text(stringResource(R.string.cart_coupon_requires_sign_in))
            if (onSaveGuestCoupon != null) {
                if (guestDraft == null) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInput,
                        label = { Text(stringResource(R.string.cart_coupon_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = inputError != null,
                        enabled = !busy,
                    )
                    OutlinedButton(
                        onClick = onSaveGuestCoupon, enabled = !busy && input.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.cart_coupon_save_draft))
                    }
                } else {
                    Text(stringResource(R.string.cart_coupon_draft_saved, guestDraft))
                    OutlinedButton(onClick = onClearGuestCoupon, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cart_coupon_clear_draft))
                    }
                }
            }
            OutlinedButton(onClick = onSignIn, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cart_coupon_sign_in))
            }
        } else if (activeCode != null) {
            Text(stringResource(R.string.cart_coupon_confirmed, activeCode))
            OutlinedButton(onClick = onRemove, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cart_coupon_remove))
            }
        } else {
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                label = { Text(stringResource(R.string.cart_coupon_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = inputError != null,
                enabled = !busy,
            )
            Button(onClick = onApply, enabled = !busy && input.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cart_coupon_apply))
            }
        }
        if ((signedIn || onSaveGuestCoupon != null) && inputError != null) {
            val label = when (inputError) {
                CouponInputError.SIGN_IN -> R.string.cart_coupon_requires_sign_in
                CouponInputError.FORMAT -> R.string.cart_coupon_format
                CouponInputError.REJECTED -> R.string.cart_coupon_error
                CouponInputError.UNAVAILABLE -> R.string.cart_coupon_unavailable
            }
            Text(stringResource(label), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CartLineRow(
    title: String,
    sku: String,
    quantity: Int,
    available: Int,
    price: String,
    enabled: Boolean,
    decreaseLabel: String,
    increaseLabel: String,
    removeLabel: String,
    onSetQuantity: (Int) -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit,
) {
    var editing by remember(enabled, quantity, available) { mutableStateOf(false) }
    val cap = minOf(available, CART_QUANTITY_LIMIT)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(IraniyaraghTokens.SpacingSm),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingXs),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sku, style = MaterialTheme.typography.bodySmall)
            Text(price, style = MaterialTheme.typography.bodyMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingSm),
            ) {
                OutlinedButton(
                    onClick = onDecrease,
                    enabled = enabled && quantity - 1 in 1..cap,
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = decreaseLabel },
                ) { Text("−") }
                OutlinedButton(
                    onClick = { editing = true },
                    enabled = enabled && cap > 0,
                    modifier = Modifier.heightIn(min = 48.dp).weight(1f),
                ) { Text(stringResource(R.string.cart_quantity_button, Persian.formatNumber(quantity.toLong()))) }
                OutlinedButton(
                    onClick = onIncrease,
                    enabled = enabled && quantity < cap,
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = increaseLabel },
                ) { Text("+") }
            }
            OutlinedButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = removeLabel },
            ) { Text(removeLabel) }
        }
    }
    if (editing && enabled) {
        CartQuantityEditorDialog(
            title = title, currentQuantity = quantity, available = available,
            onCommit = { value -> editing = false; onSetQuantity(value) },
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun TotalRow(label: String, amount: java.math.BigInteger) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        PriceText(amount = amount)
    }
}
