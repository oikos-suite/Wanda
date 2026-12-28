package com.wander.android.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.SecretField

/** Opens the vault on this phone, as one part of a dialog about something else. */
@Composable
internal fun VaultDoorPanel(viewModel: VaultDoorViewModel = hiltViewModel()) {
    val door by viewModel.door.collectAsStateWithLifecycle()
    Text(text = stringResource(door.title), style = MaterialTheme.typography.titleMedium)
    VaultDoorContent(door, viewModel)
}

@get:StringRes
internal val VaultDoor.title: Int
    get() = if (this is VaultDoor.NewCode) R.string.vault_code_title else R.string.cloud_backup_unlock_title

@Composable
internal fun VaultDoorContent(door: VaultDoor, viewModel: VaultDoorViewModel) {
    LaunchedEffect(Unit) { viewModel.look() }
    VaultDoorContent(
        door = door,
        onUnlock = viewModel::unlock,
        onKeepCode = viewModel::keepCode,
        onRetry = viewModel::look
    )
}

@Composable
internal fun VaultDoorContent(
    door: VaultDoor,
    onUnlock: (String) -> Unit,
    onKeepCode: () -> Unit,
    onRetry: () -> Unit
) = Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
    when (door) {
        is VaultDoor.Looking -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            LoadingIndicator()
        }
        is VaultDoor.Sealed -> SealedVault(door, onUnlock)
        is VaultDoor.NewCode -> NewVaultCode(door, onKeepCode)
        is VaultDoor.Stuck -> {
            Explanation(door.reason.resolve(LocalContext.current))
            TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.vault_try_again))
            }
        }
        is VaultDoor.Open -> Explanation(stringResource(R.string.vault_open))
    }
}

/**
 * `remember`, not `rememberSaveable`, for the reason [BackupPassphraseDialog] gives: a passphrase
 * does not belong in a saved-state bundle, and retyping one field after a rotation is cheap.
 */
@Composable
private fun SealedVault(door: VaultDoor.Sealed, onUnlock: (String) -> Unit) {
    var secret by remember { mutableStateOf("") }
    val submit = { if (secret.isNotBlank()) onUnlock(secret) }

    Explanation(stringResource(R.string.vault_unlock_message))
    SecretField(
        value = secret,
        onValueChange = { secret = it },
        label = stringResource(R.string.vault_unlock_field),
        enabled = !door.busy,
        isError = door.failure != null,
        supportingText = door.failure?.resolve(LocalContext.current),
        onDone = submit
    )
    FilledTonalButton(
        onClick = submit,
        enabled = !door.busy && secret.isNotBlank(),
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(if (door.busy) R.string.cloud_backup_unlocking else R.string.cloud_backup_unlock_confirm))
    }
}

/** The one showing of the code. It opens nothing until [onKeep] says it is written down. */
@Composable
private fun NewVaultCode(door: VaultDoor.NewCode, onKeep: () -> Unit) {
    val context = LocalContext.current
    Explanation(stringResource(R.string.vault_code_message))
    SecretToKeep(door.code)
    door.failure?.let {
        Text(
            text = it.resolve(context),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
    TextButton(onClick = { context.copySecret(door.code) }, shapes = ButtonDefaults.shapes()) {
        Text(stringResource(R.string.vault_code_copy))
    }
    FilledTonalButton(
        onClick = onKeep,
        enabled = !door.busy,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(if (door.busy) R.string.vault_code_saving else R.string.vault_code_kept))
    }
}

@Composable
private fun Explanation(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)
