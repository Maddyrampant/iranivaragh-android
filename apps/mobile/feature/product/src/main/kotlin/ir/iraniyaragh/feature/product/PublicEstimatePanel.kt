package ir.iraniyaragh.feature.product

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.model.PublicCommerceEstimateRepository
import ir.iraniyaragh.core.model.PublicEstimateRequest
import ir.iraniyaragh.core.model.PublicLineEstimate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

data class PublicEstimateState(
    val request: PublicEstimateRequest? = null,
    val value: PublicLineEstimate? = null,
    val failed: Boolean = false,
)

@HiltViewModel
class PublicEstimateViewModel @Inject constructor(
    private val repository: PublicCommerceEstimateRepository,
) : ViewModel() {
    private val result = MutableStateFlow(PublicEstimateState())
    val state = result.asStateFlow()

    // LaunchedEffect owns cancellation on route change, variant change and quantity change.
    suspend fun load(request: PublicEstimateRequest) {
        result.value = PublicEstimateState(request = request)
        delay(250)
        result.value = when (val response = repository.estimate(request)) {
            is AppResult.Success -> PublicEstimateState(request, response.data)
            is AppResult.Failure -> PublicEstimateState(request, failed = true)
        }
    }
}

@Composable
internal fun PublicEstimatePanel(variantId: String, quantity: Int, onChooseTier: ((Int) -> Unit)?) {
    val model: PublicEstimateViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    var attempt by remember(variantId) { mutableIntStateOf(0) }
    val request = remember(variantId, quantity) { PublicEstimateRequest(variantId, quantity) }
    LaunchedEffect(request, attempt) { model.load(request) }
    if (state.request != request) return
    val estimate = state.value
    val scale = designScale()
    if (state.failed) {
        Column(verticalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
            Text(stringResource(R.string.product_estimate_unavailable), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { attempt++ }) { Text(stringResource(R.string.product_estimate_retry)) }
        }
        return
    }
    if (estimate == null) {
        LoadingRow(compact = true)
        return
    }
    if (estimate.current == null && estimate.tiers.isEmpty() && !estimate.needsDestination) return
    val format = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("fa-IR")) }
    val toman = stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(scale.spaceMd), verticalArrangement = Arrangement.spacedBy(scale.spaceXs)) {
            SectionHeader(title = stringResource(R.string.product_estimate_title))
            estimate.current?.let { current ->
                Text(stringResource(R.string.product_estimate_total, MoneyFormatter.toman(current.lineTotal.amount, toman)))
                current.unitPrice?.let { Text(stringResource(R.string.product_estimate_unit, MoneyFormatter.toman(it.amount, toman))) }
                if (current.tierSaving.amount.signum() > 0) {
                    Text(stringResource(R.string.product_estimate_saving, MoneyFormatter.toman(current.tierSaving.amount, toman)))
                }
            }
            estimate.tiers.forEach { tier ->
                val tierLabel = stringResource(
                    R.string.product_estimate_tier,
                    format.format(tier.quantity),
                    MoneyFormatter.toman(tier.lineTotal.amount, toman),
                )
                if (onChooseTier == null) {
                    Text(tierLabel)
                } else {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = tier.quantity != quantity,
                        onClick = { onChooseTier(tier.quantity) },
                    ) { Text(tierLabel) }
                }
            }
            if (estimate.needsDestination) {
                Text(stringResource(R.string.product_estimate_destination), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
