package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.SecretField
import com.wander.android.ui.components.WandaDialog

/**
 * Asks for the account passphrase that opens the vault key on a phone paired by QR.
 *
 * `remember`, not `rememberSaveable`, for the reason [BackupPassphraseDialog] gives: a passphrase
 * does not belong in a saved-state bundle, and retyping one field after a rotation is cheap.
 */
@Composable
internal fun VaultUnlockDialog(onUnlock: (String) -> Unit, onDismiss: () -> Unit) {
    var passphrase by remember { mutableStateOf("") }
    val submit = { if (passphrase.isNotBlank()) onUnlock(passphrase) }

    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cloud_backup_unlock_title)) },
        text = {
            Column {
                Text(stringResource(R.string.cloud_backup_unlock_message))
                SecretField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.cloud_backup_unlock_field),
                    onDone = submit,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = passphrase.isNotBlank(), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.cloud_backup_unlock_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
