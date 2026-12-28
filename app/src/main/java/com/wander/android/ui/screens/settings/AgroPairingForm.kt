package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroAuthError
import com.wander.android.ui.components.SecretField
import com.wander.android.ui.components.addressKeyboard
import com.wander.android.ui.components.identifierKeyboard

/**
 * The fields for both modes.
 *
 * Signing in and signing up differ by one field each — a passphrase you already have, or an invite
 * code you may have been given — so they share a form rather than duplicating the server and
 * username entry, which behave identically in both.
 */
@Composable
internal fun AgroPairingForm(
    mode: AgroPairingMode,
    server: String,
    username: String,
    passphrase: String,
    inviteCode: String,
    enabled: Boolean,
    defaultServer: String,
    state: AgroPairingState,
    onServerChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onInviteCodeChange: (String) -> Unit,
    onKolbxyz: () -> Unit,
    onModeChange: (AgroPairingMode) -> Unit
) {
    if (mode == AgroPairingMode.PAIR) {
        ScanPairingCodeButton(enabled = enabled)

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    }

    OutlinedTextField(
        value = server,
        onValueChange = onServerChange,
        label = { Text(stringResource(R.string.settings_server)) },
        placeholder = { Text(defaultServer.substringAfter("://")) },
        supportingText = { Text(stringResource(R.string.settings_https_assumed_use_http_plain)) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = addressKeyboard(ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text(stringResource(R.string.common_username)) },
        supportingText = if (mode == AgroPairingMode.CREATE) {
            { Text(stringResource(R.string.settings_letters_digits_dots_dashes_underscores)) }
        } else {
            null
        },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = identifierKeyboard(ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )

    if (mode == AgroPairingMode.CREATE) {
        OutlinedTextField(
            value = inviteCode,
            onValueChange = onInviteCodeChange,
            label = { Text(stringResource(R.string.settings_invite_code_optional)) },
            supportingText = {
                Text(stringResource(R.string.settings_some_servers_let_anyone_hold))
            },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = identifierKeyboard(),
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        SecretField(
            value = passphrase,
            onValueChange = onPassphraseChange,
            label = stringResource(R.string.settings_passphrase_device_token),
            supportingText = stringResource(R.string.settings_account_passphrase_device_token_app),
            enabled = enabled
        )
    }

    PairingProgress(state)
    // The server turned the passphrase away for this, so it offers the way in it wants instead.
    val error = (state as? AgroPairingState.Failed)?.error
    if (error is AgroAuthError.SignInWithKolbxyz || error is AgroAuthError.LinkFirst) {
        KolbxyzButton(onClick = onKolbxyz, enabled = enabled)
    }

    TextButton(
        onClick = {
            onModeChange(
                if (mode == AgroPairingMode.CREATE) AgroPairingMode.PAIR else AgroPairingMode.CREATE
            )
        },
        enabled = enabled,
        shapes = ButtonDefaults.shapes()
    ) {
        Text(
            stringResource(
                if (mode == AgroPairingMode.CREATE) {
                    R.string.agro_pairing_have_account
                } else {
                    R.string.agro_pairing_create_on_server
                }
            )
        )
    }
}
