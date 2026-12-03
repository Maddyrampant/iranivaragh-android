package ir.iraniyaragh.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.designsystem.ErrorRow
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme
import ir.iraniyaragh.core.designsystem.IraniyaraghTokens
import ir.iraniyaragh.core.designsystem.LoadingRow
import ir.iraniyaragh.core.model.AddressDraft
import ir.iraniyaragh.core.model.CustomerAccount

@Composable
fun ProfileRoute(
    onSessionsClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onServicesClick: () -> Unit = {},
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProfileViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }
    ProfileScreen(
        state = state,
        onInitialize = viewModel::initialize,
        onRetry = viewModel::load,
        onSaveProfile = viewModel::updateProfile,
        onSaveAddresses = viewModel::replaceAddresses,
        onSessionsClick = onSessionsClick,
        onWishlistClick = onWishlistClick,
        onServicesClick = onServicesClick,
        onSignOut = viewModel::signOut,
        onDismissError = viewModel::dismissError,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onInitialize: () -> Unit,
    onRetry: () -> Unit,
    onSaveProfile: (String?, String?) -> Unit,
    onSaveAddresses: (List<AddressDraft>) -> Unit,
    onSessionsClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onServicesClick: () -> Unit = {},
    onSignOut: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var firstName by remember { mutableStateOf(state.account?.firstName.orEmpty()) }
    var lastName by remember { mutableStateOf(state.account?.lastName.orEmpty()) }
    var label by remember { mutableStateOf("") }
    var receiver by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var addressLine by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(IraniyaraghTokens.SpacingMd),
        verticalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingMd),
    ) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading && state.account == null) LoadingRow()
        state.error?.let {
            ErrorRow(
                message = stringResource(ir.iraniyaragh.core.designsystem.R.string.error_generic),
                onRetry = onDismissError,
            )
        }
        when {
            state.needsInitialization -> Button(onClick = onInitialize, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_initialize))
            }

            state.account == null -> Text(stringResource(R.string.profile_empty))
            else -> {
                AccountSummary(state.account)
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text(stringResource(R.string.profile_first_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(stringResource(R.string.profile_last_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { onSaveProfile(firstName, lastName) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.profile_save))
                }
                AddressForm(
                    label = label,
                    receiver = receiver,
                    mobile = mobile,
                    province = province,
                    city = city,
                    addressLine = addressLine,
                    postalCode = postalCode,
                    onLabelChange = { label = it },
                    onReceiverChange = { receiver = it },
                    onMobileChange = { mobile = it },
                    onProvinceChange = { province = it },
                    onCityChange = { city = it },
                    onAddressLineChange = { addressLine = it },
                    onPostalCodeChange = { postalCode = it },
                    onSave = {
                        onSaveAddresses(
                            state.account.addresses.map { address ->
                                AddressDraft(
                                    label = address.label,
                                    receiverName = address.receiverName,
                                    mobile = address.mobile,
                                    provinceCode = address.provinceCode,
                                    city = address.city,
                                    addressLine = address.addressLine,
                                    postalCode = address.postalCode,
                                    isDefault = address.isDefault,
                                )
                            } + AddressDraft(
                                label = label,
                                receiverName = receiver,
                                mobile = mobile,
                                provinceCode = province,
                                city = city,
                                addressLine = addressLine,
                                postalCode = postalCode.takeIf(String::isNotBlank),
                            ),
                        )
                    },
                )
                if (state.saved) {
                    Text(stringResource(R.string.profile_saved), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        OutlinedButton(onClick = onServicesClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.profile_services))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(IraniyaraghTokens.SpacingSm),
        ) {
            OutlinedButton(onClick = onSessionsClick, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.profile_sessions))
            }
            OutlinedButton(onClick = onWishlistClick, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.profile_wishlist))
            }
        }
        OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(ir.iraniyaragh.core.designsystem.R.string.action_retry))
        }
        Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.profile_sign_out))
        }
    }
}

@Composable
private fun AccountSummary(account: CustomerAccount) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(IraniyaraghTokens.SpacingMd)) {
            Text(stringResource(R.string.profile_mobile, account.mobile), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.profile_version, account.version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            account.addresses.forEach { address ->
                Text(
                    stringResource(R.string.profile_address, address.label, address.addressLine),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun AddressForm(
    label: String,
    receiver: String,
    mobile: String,
    province: String,
    city: String,
    addressLine: String,
    postalCode: String,
    onLabelChange: (String) -> Unit,
    onReceiverChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onProvinceChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onAddressLineChange: (String) -> Unit,
    onPostalCodeChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    Text(stringResource(R.string.profile_addresses), style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(value = label, onValueChange = onLabelChange, label = { Text(stringResource(R.string.address_label)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = receiver, onValueChange = onReceiverChange, label = { Text(stringResource(R.string.address_receiver)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = mobile, onValueChange = onMobileChange, label = { Text(stringResource(R.string.address_mobile)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = province, onValueChange = onProvinceChange, label = { Text(stringResource(R.string.address_province)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = city, onValueChange = onCityChange, label = { Text(stringResource(R.string.address_city)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = addressLine, onValueChange = onAddressLineChange, label = { Text(stringResource(R.string.address_line)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = postalCode, onValueChange = onPostalCodeChange, label = { Text(stringResource(R.string.address_postal_code)) }, modifier = Modifier.fillMaxWidth())
    Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.address_save))
    }
}
