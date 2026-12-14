package ir.iraniyaragh.feature.cart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import ir.iraniyaragh.core.common.Persian

internal const val CART_QUANTITY_LIMIT = 999_999

internal fun parseCartQuantity(text: String, available: Int): Int? {
    val digits = Persian.toLatinDigits(text.trim())
    if (digits.isBlank() || digits.length > 6 || digits.any { it !in '0'..'9' }) return null
    return digits.toIntOrNull()?.takeIf { it in 1..minOf(CART_QUANTITY_LIMIT, available) }
}

@Composable
fun CartQuantityEditorDialog(
    title: String,
    currentQuantity: Int,
    available: Int,
    onCommit: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by rememberSaveable(currentQuantity) { mutableStateOf(Persian.toPersianDigits(currentQuantity.toString())) }
    val cap = minOf(CART_QUANTITY_LIMIT, available).coerceAtLeast(0)
    val parsed = parseCartQuantity(value, cap)
    val maySave = parsed != null && parsed != currentQuantity
    val save = { parsed?.takeIf { maySave }?.let(onCommit); Unit }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cart_quantity_edit)) },
        text = {
            Column {
                Text(title)
                OutlinedTextField(
                    value = value,
                    onValueChange = { next -> if (next.length <= 6) value = next },
                    label = { Text(stringResource(R.string.cart_quantity_field)) },
                    singleLine = true,
                    isError = parsed == null,
                    supportingText = {
                        if (cap == 0) Text(stringResource(R.string.cart_quantity_none))
                        else Text(stringResource(R.string.cart_quantity_cap, Persian.formatNumber(cap.toLong())))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                )
            }
        },
        confirmButton = {
            Button(onClick = save, enabled = maySave) { Text(stringResource(R.string.cart_quantity_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cart_quantity_cancel)) } },
    )
}
