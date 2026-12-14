package ir.iraniyaragh.feature.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.designsystem.IraniyaraghTokens
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.model.BasketShippingEstimate
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.DeliveryGeography
import ir.iraniyaragh.core.model.PublicEstimateRequest

@Composable
internal fun GuestShippingDialog(
    lines: List<PublicEstimateRequest>,
    loadDestinations: suspend () -> AppResult<DeliveryGeography>,
    estimate: suspend (List<PublicEstimateRequest>, DeliveryDestination) -> AppResult<BasketShippingEstimate>,
    onDismiss: () -> Unit,
) {
    var geographyLoad by remember { mutableIntStateOf(0) }
    var geographyResult by remember(geographyLoad) { mutableStateOf<AppResult<DeliveryGeography>?>(null) }
    LaunchedEffect(geographyLoad) { geographyResult = loadDestinations() }
    val geography = (geographyResult as? AppResult.Success)?.data
    var provinceId by remember(geography) { mutableStateOf<String?>(null) }
    var cityId by remember(geography, provinceId) { mutableStateOf<String?>(null) }
    val province = geography?.provinces?.firstOrNull { it.id == provinceId }
    val city = province?.cities?.firstOrNull { it.id == cityId }
    val destination = if (geography != null && province != null && city != null) {
        DeliveryDestination(geography.version, province.id, city.id)
    } else null
    var retry by remember(destination, lines) { mutableIntStateOf(0) }
    var result by remember(destination, lines, retry) { mutableStateOf<AppResult<BasketShippingEstimate>?>(null) }
    LaunchedEffect(destination, lines, retry) {
        if (destination != null) result = estimate(lines, destination)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cart_check_shipping)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingSm),
            ) {
                Text(stringResource(R.string.cart_shipping_estimate_note))
                when (geographyResult) {
                    null -> LoadingRow()
                    is AppResult.Failure -> {
                        Text(stringResource(R.string.cart_shipping_estimate_error))
                        OutlinedButton(onClick = { geographyLoad++ }) { Text(stringResource(R.string.cart_retry)) }
                    }
                    is AppResult.Success -> {
                        ShippingDestinationMenu(
                            province?.name ?: stringResource(R.string.cart_shipping_province),
                            geography?.provinces.orEmpty().map { it.id to it.name },
                        ) { provinceId = it }
                        ShippingDestinationMenu(
                            city?.name ?: stringResource(R.string.cart_shipping_city),
                            province?.cities.orEmpty().map { it.id to listOfNotNull(it.name, it.county).joinToString("، ") },
                        ) { cityId = it }
                        if (destination != null) when (val estimateResult = result) {
                            null -> LoadingRow()
                            is AppResult.Failure -> {
                                Text(stringResource(R.string.cart_shipping_estimate_error))
                                val stale = estimateResult.error.code == "SHIPPING_QUOTE_CHANGED"
                                OutlinedButton(onClick = { if (stale) geographyLoad++ else retry++ }) {
                                    Text(stringResource(R.string.cart_retry))
                                }
                            }
                            is AppResult.Success -> ShippingEstimateMessage(estimateResult.data)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cart_shipping_close)) } },
    )
}

@Composable
private fun ShippingDestinationMenu(label: String, choices: List<Pair<String, String>>, select: (String) -> Unit) {
    var open by remember(choices) { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { open = true }, enabled = choices.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(label)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { open = false; select(id) })
            }
        }
    }
}

@Composable
private fun ShippingEstimateMessage(shipping: BasketShippingEstimate) {
    when (shipping) {
        BasketShippingEstimate.NotOffered -> Text(stringResource(R.string.cart_shipping_not_offered))
        BasketShippingEstimate.ChooseDestination -> Text(stringResource(R.string.cart_shipping_city))
        is BasketShippingEstimate.Free -> Text(stringResource(R.string.cart_shipping_free_method, shipping.methodTitle))
        is BasketShippingEstimate.Progress -> {
            Text(stringResource(R.string.cart_shipping_progress_method, shipping.methodTitle))
            if (shipping.remainingAmount.amount.signum() > 0) {
                val toman = stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman)
                Text(stringResource(R.string.cart_shipping_remaining_amount, MoneyFormatter.toman(shipping.remainingAmount.amount, toman)))
            }
            if (shipping.remainingQuantity > 0) {
                Text(stringResource(R.string.cart_shipping_remaining_quantity, shipping.remainingQuantity))
            }
            LinearProgressIndicator(progress = { shipping.percent / 100f }, modifier = Modifier.fillMaxWidth())
        }
    }
}
