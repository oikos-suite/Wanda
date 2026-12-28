package com.wander.android.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.sources.agro.VaultAccess
import com.wander.android.ui.components.GroupedCard

/**
 * Says so when this phone has no vault key, and so sends what it plays to Agro readable.
 *
 * Without the key the handoff cannot be sealed, and it used to go out in the clear with nothing
 * anywhere saying so — a phone paired by QR looked exactly as private as one paired by passphrase.
 * Shown only while that is true; unlocking here is the same dialog the backup rows open.
 */
@Composable
internal fun UnencryptedPresenceNotice(onPair: () -> Unit, viewModel: CloudBackupViewModel = hiltViewModel()) {
    val access by viewModel.access.collectAsStateWithLifecycle()
    var unlocking by remember { mutableStateOf(false) }

    if (access != VaultAccess.NO_VAULT_KEY && access != VaultAccess.KEYLESS_SERVER_TOO_OLD) return

    if (unlocking) VaultDoorDialog(onDismiss = { unlocking = false })

    GroupedCard(
        items = listOf<@Composable () -> Unit>({
            SettingsRow(
                title = stringResource(R.string.settings_presence_unencrypted),
                subtitle = stringResource(
                    if (access == VaultAccess.NO_VAULT_KEY) {
                        R.string.settings_presence_unencrypted_sub
                    } else {
                        R.string.settings_presence_unencrypted_old_server
                    }
                ),
                onClick = if (access == VaultAccess.NO_VAULT_KEY) ({ unlocking = true }) else onPair,
                destructive = true,
                icon = Icons.Rounded.LockOpen
            )
        })
    )
}
