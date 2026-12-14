package ir.iraniyaragh.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun QuickCartVariantDialog(
    options: QuickCartOptions,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.compare_choose_variant)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item { Text(options.product.name) }
                items(options.variants, key = { it.id }) { variant ->
                    val label = variant.attributeValues.filter { it.isVariantAxis }
                        .map { it.optionLabel }.filter { it.isNotBlank() }.distinct().joinToString("، ")
                    OutlinedButton(onClick = { onChoose(variant.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(label.ifBlank { variant.title?.takeIf { it.isNotBlank() } ?: variant.sku })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.quick_cart_cancel)) }
        },
    )
}
