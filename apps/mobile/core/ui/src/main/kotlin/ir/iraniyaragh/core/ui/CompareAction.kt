package ir.iraniyaragh.core.ui

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.iraniyaragh.core.model.ProductSummary

data class CompareActions(val selectedSlugs: Set<String>, val toggle: (ProductSummary) -> Unit)
val LocalCompareActions = staticCompositionLocalOf<CompareActions?> { null }

@Composable
fun CompareAction(product: ProductSummary, modifier: Modifier = Modifier) {
    val actions = LocalCompareActions.current ?: return
    val selected = product.slug in actions.selectedSlugs
    IconToggleButton(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        checked = selected,
        onCheckedChange = { actions.toggle(product) },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_compare_products),
            contentDescription = stringResource(
                if (selected) R.string.compare_remove_description else R.string.compare_add_description,
                product.name,
            ),
        )
    }
}
