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
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.wander.android.ui.components.RevealSecretButton
import com.wander.android.ui.components.addressKeyboard
import com.wander.android.ui.components.identifierKeyboard
import com.wander.android.ui.components.secretKeyboard
import com.wander.android.ui.components.secretTransformation
import com.wander.android.ui.components.staticPageGlow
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

    Column(modifier = Modifier.fillMaxSize().staticPageGlow().safeDrawingPadding().padding(bottom = 12.dp)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            LoginHeader(
                icon = Icons.Rounded.Cloud,
                title = stringResource(R.string.login_connect_navidrome),
                note = stringResource(R.string.login_password_stored_android_keystore_only)
            )
            NavidromeFields(state, viewModel)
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
            onCancel = onDone,
            submitLabel = stringResource(R.string.login_sign),
            onSubmit = viewModel::signIn,
            enabled = state.canSubmit,
            busy = state.isConnecting
        )
    }
}

/** Server, user name and password as one group of tiles. */
@Composable
private fun NavidromeFields(state: NavidromeLoginState, viewModel: NavidromeLoginViewModel) {
    var shown by remember { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp)
    ) {
        LoginField(
            value = state.serverUrl,
            onValueChange = viewModel::onServerUrlChange,
            label = stringResource(R.string.login_server_address),
            icon = Icons.Rounded.Dns,
            index = 0,
            count = FIELD_COUNT,
            placeholder = stringResource(R.string.login_music_example_com),
            keyboardOptions = addressKeyboard(ImeAction.Next)
        )
        LoginField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = stringResource(R.string.common_username),
            icon = Icons.Rounded.Person,
            index = 1,
            count = FIELD_COUNT,
            keyboardOptions = identifierKeyboard(ImeAction.Next)
        )
        LoginField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = stringResource(R.string.login_password),
            icon = Icons.Rounded.Key,
            index = 2,
            count = FIELD_COUNT,
            visualTransformation = secretTransformation(shown),
            keyboardOptions = secretKeyboard(),
            keyboardActions = KeyboardActions(onDone = { if (state.canSubmit) viewModel.signIn() }),
            trailing = { RevealSecretButton(shown, onToggle = { shown = !shown }) }
        )
    }
}

private const val FIELD_COUNT = 3
