package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.text.uiText

/**
 * What the pairing dialog holds from the button to an open vault, one under another. Laid out on a
 * page because a dialog is a window of its own, which the film does not see.
 */
@Composable
internal fun KolbxyzShotPage(dark: Boolean) = ShotFrame(dark) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 40.dp)
    ) {
        Step(R.string.agro_pairing_title_pair) {
            KolbxyzPairingForm(KolbxyzOffer.Offered("https://agro.example"), AgroPairingState.InBrowser, onKolbxyz = {})
        }
        Step(R.string.agro_pairing_title_connected) {
            AgroPairedMessage(AgroPairingState.Paired("Kolb", "Pixel 9", withKolbxyz = true))
            Vault(VaultDoor.NewCode("7K2M-QX9D-4HTR-W0NB-83FC"))
        }
        Step(R.string.cloud_backup_unlock_title) {
            Vault(VaultDoor.Sealed(failure = uiText(R.string.vault_unlock_wrong)))
        }
    }
}

@Composable
private fun Vault(door: VaultDoor) = VaultDoorContent(door, onUnlock = {}, onKeepCode = {}, onRetry = {})

@Composable
private fun Step(title: Int, content: @Composable () -> Unit) {
    Surface(
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
            Text(text = stringResource(title), style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}
