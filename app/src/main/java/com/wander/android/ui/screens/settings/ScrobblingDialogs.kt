package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.text.UiText
import com.wander.android.ui.components.SecretField
import com.wander.android.ui.components.WandaDialog
import com.wander.android.ui.components.text

/** Pasting a ListenBrainz user token. Checked with ListenBrainz before it is kept. */
@Composable
internal fun ListenBrainzTokenDialog(
    busy: Boolean,
    error: UiText?,
    onOpenSettings: () -> Unit,
    onConnect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var token by remember { mutableStateOf("") }
    val ready = token.isNotBlank() && !busy
    val submit = { if (ready) onConnect(token) }
    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scrobbling_lb_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.scrobbling_lb_message))
                TextButton(onClick = onOpenSettings, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.scrobbling_lb_open))
                }
                SecretField(token, { token = it }, stringResource(R.string.scrobbling_token), onDone = submit)
                ErrorLine(error)
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = ready, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.scrobbling_connect))
            }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

/** The user's own Last.fm key, for a build that ships none. Kept on this phone with the sign-ins. */
@Composable
internal fun LastFmKeyDialog(
    busy: Boolean,
    error: UiText?,
    onCreateKey: () -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var key by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    val ready = key.isNotBlank() && secret.isNotBlank() && !busy
    val submit = { if (ready) onSave(key, secret) }
    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scrobbling_lfm_key_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.scrobbling_lfm_key_message))
                Text(stringResource(R.string.scrobbling_lfm_key_pro))
                TextButton(onClick = onCreateKey, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.scrobbling_lfm_key_open))
                }
                SecretField(
                    value = key,
                    onValueChange = { key = it },
                    label = stringResource(R.string.scrobbling_lfm_api_key),
                    imeAction = ImeAction.Next
                )
                SecretField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = stringResource(R.string.scrobbling_lfm_api_secret),
                    onDone = submit
                )
                ErrorLine(error)
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = ready, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.scrobbling_lfm_continue))
            }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

/** Waiting for the user to approve Wanda on Last.fm's own page, then finishing the sign-in. */
@Composable
internal fun LastFmApproveDialog(
    busy: Boolean,
    error: UiText?,
    onReopen: () -> Unit,
    onApproved: () -> Unit,
    onDismiss: () -> Unit
) {
    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scrobbling_lfm_approve_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.scrobbling_lfm_approve_message))
                TextButton(onClick = onReopen, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.scrobbling_lfm_reopen))
                }
                ErrorLine(error)
            }
        },
        confirmButton = {
            TextButton(onClick = onApproved, enabled = !busy, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.scrobbling_lfm_approved))
            }
        },
        dismissButton = { CancelButton(onDismiss) }
    )
}

@Composable
private fun ErrorLine(error: UiText?) {
    error?.let {
        Text(
            text = stringResource(R.string.scrobbling_failed, it.text()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun CancelButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.common_cancel)) }
}
