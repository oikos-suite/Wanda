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
 * What the pairing dialog holds once kolbxyz is offered, then once the phone is signed in. Laid out
 * on a page, one under another, so that each step is seen whole.
 */
@Composable
internal fun KolbxyzShotPage(dark: Boolean) = Steps(dark) {
    Step(R.string.agro_pairing_title_pair) {
        KolbxyzPairingForm(KolbxyzOffer.Offered("https://agro.example"), AgroPairingState.InBrowser, onKolbxyz = {})
    }
    Step(R.string.agro_pairing_title_connected) {
        AgroPairedMessage(AgroPairingState.Paired("Kolb", "Pixel 9", withKolbxyz = true))
    }
}

/** Opening the vault, laid out the same way: the account's first code, then a wrong one typed on another phone. */
@Composable
internal fun VaultDoorShotPage(dark: Boolean) = Steps(dark) {
    Vault(VaultDoor.NewCode("7K2M-QX9D-4HTR-W0NB-83FC"))
    Vault(VaultDoor.Sealed(failure = uiText(R.string.vault_unlock_wrong)))
}

@Composable
private fun Steps(dark: Boolean, steps: @Composable () -> Unit) = ShotFrame(dark) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 40.dp)
    ) {
        steps()
    }
}

@Composable
private fun Vault(door: VaultDoor) = Step(door.title) {
    VaultDoorContent(door, onUnlock = {}, onKeepCode = {}, onRetry = {})
}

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
