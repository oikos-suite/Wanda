package com.wander.android.ui.screens.settings

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroSignup

/** What a completed pairing looks like, in the words of the server that confirmed it. */
@Composable
internal fun AgroPairedMessage(state: AgroPairingState.Paired) {
    Text(
        text = stringResource(R.string.settings_signed_as, state.username),
        style = MaterialTheme.typography.bodyMedium
    )
    Text(
        text = stringResource(
            if (state.withKolbxyz) R.string.kolbxyz_connected_petname else R.string.agro_paired_petname,
            state.petname
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * The one and only showing of a new account's passphrase.
 *
 * The server hashes it before answering and genuinely cannot produce it again, so this screen is
 * the whole recovery story. It is presented as something to copy now, not as a receipt.
 */
@Composable
internal fun AgroRegisteredMessage(signup: AgroSignup, server: String) {
    val context = LocalContext.current

    Text(
        text = stringResource(R.string.settings_now_exists, signup.username, server),
        style = MaterialTheme.typography.bodyMedium
    )
    Text(
        text = stringResource(R.string.settings_write_passphrase_down_server_stores),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
    SecretToKeep(signup.passphrase)
    TextButton(onClick = { context.copySecret(signup.passphrase) }, shapes = ButtonDefaults.shapes()) {
        Text(stringResource(R.string.settings_copy_passphrase))
    }

    if (signup.isPending) {
        Text(
            text = stringResource(R.string.settings_server_holds_new_accounts_until),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
