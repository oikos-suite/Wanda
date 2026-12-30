package com.wander.android.ui.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.permissions.rememberLocalNetworkGate
import com.wander.android.ui.components.HomeAddressNotice
import com.wander.android.ui.components.RevealSecretButton
import com.wander.android.ui.components.addressKeyboard
import com.wander.android.ui.components.identifierKeyboard
import com.wander.android.ui.components.secretKeyboard
import com.wander.android.ui.components.secretTransformation
import com.wander.android.ui.components.text

@Composable
fun NavidromeLoginScreen(
    onDone: () -> Unit,
    viewModel: NavidromeLoginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSignedIn) {
        if (state.isSignedIn) onDone()
    }

    // Android 16 and later refuse a local address until this is granted, without saying so. Asked
    // only of somebody who typed one.
    val withLocalNetwork = rememberLocalNetworkGate()
    NavidromeLoginForm(
        state = state,
        edits = remember(viewModel) {
            NavidromeLoginEdits(
                onServerUrl = viewModel::onServerUrlChange,
                onHomeUrl = viewModel::onHomeUrlChange,
                onUsername = viewModel::onUsernameChange,
                onPassword = viewModel::onPasswordChange
            )
        },
        onSignIn = { if (state.homeUrl.isBlank()) viewModel.signIn() else withLocalNetwork(viewModel::signIn) },
        onCancel = onDone
    )

    state.homeNotice?.let { HomeAddressNotice(it, onDismiss = viewModel::onHomeNoticeRead) }
}

/** What typing in each field does. */
@Immutable
internal class NavidromeLoginEdits(
    val onServerUrl: (String) -> Unit,
    val onHomeUrl: (String) -> Unit,
    val onUsername: (String) -> Unit,
    val onPassword: (String) -> Unit
)

@Composable
internal fun NavidromeLoginForm(
    state: NavidromeLoginState,
    edits: NavidromeLoginEdits,
    onSignIn: () -> Unit,
    onCancel: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 12.dp)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            LoginHeader(
                icon = Icons.Rounded.Cloud,
                title = stringResource(R.string.login_connect_navidrome),
                note = stringResource(R.string.login_password_stored_android_keystore_only)
            )
            NavidromeFields(state, edits, onSignIn)
            state.error?.let { error ->
                Text(
                    text = error.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
        LoginActions(
            onCancel = onCancel,
            submitLabel = stringResource(R.string.login_sign),
            onSubmit = onSignIn,
            enabled = state.canSubmit,
            busy = state.isConnecting
        )
    }
}

/** Server, home address, user name and password as one group of tiles. */
@Composable
private fun NavidromeFields(state: NavidromeLoginState, edits: NavidromeLoginEdits, onSignIn: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp)
    ) {
        LoginField(
            value = state.serverUrl,
            onValueChange = edits.onServerUrl,
            label = stringResource(R.string.login_server_address),
            icon = Icons.Rounded.Dns,
            index = 0,
            count = FIELD_COUNT,
            placeholder = stringResource(R.string.login_music_example_com),
            keyboardOptions = addressKeyboard(ImeAction.Next)
        )
        LoginField(
            value = state.homeUrl,
            onValueChange = edits.onHomeUrl,
            label = stringResource(R.string.home_address_optional),
            icon = Icons.Rounded.Home,
            index = 1,
            count = FIELD_COUNT,
            placeholder = stringResource(R.string.home_address_example),
            keyboardOptions = addressKeyboard(ImeAction.Next)
        )
        LoginField(
            value = state.username,
            onValueChange = edits.onUsername,
            label = stringResource(R.string.common_username),
            icon = Icons.Rounded.Person,
            index = 2,
            count = FIELD_COUNT,
            keyboardOptions = identifierKeyboard(ImeAction.Next)
        )
        LoginField(
            value = state.password,
            onValueChange = edits.onPassword,
            label = stringResource(R.string.login_password),
            icon = Icons.Rounded.Key,
            index = 3,
            count = FIELD_COUNT,
            visualTransformation = secretTransformation(shown),
            keyboardOptions = secretKeyboard(),
            keyboardActions = KeyboardActions(onDone = { if (state.canSubmit) onSignIn() }),
            trailing = { RevealSecretButton(shown, onToggle = { shown = !shown }) }
        )
    }
}

private const val FIELD_COUNT = 4
