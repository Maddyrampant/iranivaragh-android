package ir.iraniyaragh.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.common.MoneyFormatter
import ir.iraniyaragh.core.common.Persian
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.designsystem.SectionHeader
import ir.iraniyaragh.core.designsystem.designScale
import ir.iraniyaragh.core.designsystem.errorLabel
import ir.iraniyaragh.core.model.LoyaltyEntryKind

@Composable
fun LoyaltyRoute(onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: LoyaltyViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session by viewModel.identity.collectAsStateWithLifecycle()
    // Never show cached points or an invite from a different account during navigation or sign-out.
    val visible = if (state.identity == session) state else LoyaltyState(identity = session, loading = session != null)
    LoyaltyScreen(visible, onSignIn, viewModel::reload, viewModel::createInvite,
        viewModel::registerReferral, viewModel::onReferralInput, modifier)
}

@Composable
internal fun LoyaltyScreen(
    state: LoyaltyState,
    onSignIn: () -> Unit,
    onReload: () -> Unit,
    onInvite: () -> Unit,
    onRegister: () -> Unit,
    onInput: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = designScale()
    val account = state.account
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(scale.contentPadding),
        verticalArrangement = Arrangement.spacedBy(scale.spaceMd),
    ) {
        item { Text(stringResource(R.string.loyalty_title), style = MaterialTheme.typography.headlineMedium) }
        if (state.identity == null) {
            item {
                Text(stringResource(R.string.loyalty_sign_in_hint))
                Button(onClick = onSignIn) { Text(stringResource(R.string.loyalty_sign_in)) }
            }
        } else {
            if (state.loading || state.busy) item { LoadingRow() }
            state.error?.let { error ->
                item { ErrorRow(errorLabel(error, stringResource(R.string.loyalty_load_error)), onReload) }
            }
            if (account != null) {
                item {
                    val toman = stringResource(ir.iraniyaragh.core.designsystem.R.string.currency_toman)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(scale.spaceMd), verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                            SectionHeader(title = stringResource(R.string.loyalty_balance, Persian.formatNumber(account.balance)))
                            account.purchaseUnitIrr?.let {
                                Text(stringResource(R.string.loyalty_purchase_rule, MoneyFormatter.toman(it, toman)))
                            } ?: Text(stringResource(R.string.loyalty_purchase_inactive))
                            val bonus = account.referralBonus
                            val floor = account.referralFloorIrr
                            if (bonus != null && floor != null) {
                                Text(stringResource(R.string.loyalty_referral_rule, Persian.formatNumber(bonus.toBigInteger()), MoneyFormatter.toman(floor, toman)))
                            } else Text(stringResource(R.string.loyalty_referral_inactive))
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(scale.spaceSm)) {
                        SectionHeader(title = stringResource(R.string.loyalty_invite_section))
                        account.inviteCode?.let { code ->
                            SelectionContainer { Text(text = code) }
                        }
                        val canUseReferral = account.referralBonus != null
                        if (canUseReferral && account.inviteCode == null) {
                            OutlinedButton(onClick = onInvite, enabled = !state.busy && !state.loading) {
                                Text(stringResource(R.string.loyalty_create_invite))
                            }
                        }
                        if (account.referralRegistered) Text(stringResource(R.string.loyalty_referral_registered))
                        if (canUseReferral && !account.referralRegistered) {
                            OutlinedTextField(
                                value = state.referralInput, onValueChange = onInput, enabled = !state.busy,
                                singleLine = true, label = { Text(stringResource(R.string.loyalty_referral_field)) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(onClick = onRegister, enabled = !state.busy && !state.loading && state.referralInput.isNotBlank()) {
                                Text(stringResource(R.string.loyalty_referral_register))
                            }
                        }
                        state.actionError?.let {
                            val message = if (it.code == "INVALID_REFERRAL_CODE") stringResource(R.string.loyalty_referral_invalid)
                            else errorLabel(it, stringResource(R.string.loyalty_action_error))
                            Text(message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                item { SectionHeader(title = stringResource(R.string.loyalty_history)) }
                if (account.recent.isEmpty()) item { Text(stringResource(R.string.loyalty_empty_history)) }
                items(account.recent, key = { it.id }) { row ->
                    val event = when (row.kind) {
                        LoyaltyEntryKind.PURCHASE -> R.string.loyalty_history_purchase
                        LoyaltyEntryKind.PURCHASE_REVERSAL -> R.string.loyalty_history_purchase_reversal
                        LoyaltyEntryKind.REFERRAL -> R.string.loyalty_history_referral
                        LoyaltyEntryKind.REFERRAL_REVERSAL -> R.string.loyalty_history_referral_reversal
                    }
                    val date = row.createdAt.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    Column {
                        Text(stringResource(event))
                        Text(stringResource(R.string.loyalty_history_detail, Persian.formatNumber(row.points), Persian.toPersianDigits(date.toString())))
                    }
                }
            }
        }
    }
}
