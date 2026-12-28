package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.explain

/**
 * The way into a server that signs in with kolbxyz: one button, and the pairing code for somebody
 * whose dashboard is already open beside them. Nothing to type, and no account to name or make.
 */
@Composable
internal fun KolbxyzPairingForm(offer: KolbxyzOffer, state: AgroPairingState, onKolbxyz: (server: String) -> Unit) {
    val busy = state is AgroPairingState.Connecting
    if (offer is KolbxyzOffer.Offered && !busy) {
        KolbxyzButton(onClick = { onKolbxyz(offer.server) }, enabled = true)
        ScanPairingCodeButton(enabled = true)
    } else {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            LoadingIndicator()
        }
    }
    PairingProgress(state)
}

@Composable
internal fun KolbxyzButton(onClick: () -> Unit, enabled: Boolean) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = null,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(stringResource(R.string.kolbxyz_sign_in))
    }
}

/** Where to go on, or why it did not work and what to do about it. */
@Composable
internal fun PairingProgress(state: AgroPairingState) {
    when (state) {
        is AgroPairingState.InBrowser -> Text(
            text = stringResource(R.string.kolbxyz_in_browser),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        is AgroPairingState.Failed -> Text(
            text = state.error.explain(LocalContext.current),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        else -> Unit
    }
}
