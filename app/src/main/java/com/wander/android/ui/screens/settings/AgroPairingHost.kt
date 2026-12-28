package com.wander.android.ui.screens.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R

/**
 * The pairing dialog with what drives it: [viewModel] for a passphrase, [kolbxyz] for a passkey.
 *
 * It asks the server how it signs people in each time it opens, so a server that has moved to
 * kolbxyz since is noticed.
 */
@Composable
internal fun AgroPairingHost(
    state: AgroPairingState,
    viewModel: SettingsViewModel,
    onLeaveForBrowser: () -> Unit,
    onDismiss: () -> Unit,
    kolbxyz: KolbxyzPairingViewModel = hiltViewModel()
) {
    val offer by kolbxyz.offer.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    LaunchedEffect(Unit) { kolbxyz.ask() }

    AgroPairingDialog(
        state = state,
        offer = offer,
        defaultServer = viewModel.agroDefaultServer,
        onKolbxyz = { server ->
            kolbxyz.start(server)?.let { address ->
                try {
                    uriHandler.openUri(address)
                    onLeaveForBrowser()
                } catch (_: IllegalArgumentException) {
                    // What Compose throws when no app opens web pages.
                    kolbxyz.cancel()
                    Toast.makeText(context, R.string.kolbxyz_no_browser, Toast.LENGTH_LONG).show()
                }
            }
        },
        onPair = viewModel::pairAgro,
        onSignUp = viewModel::signUpAgro,
        onRecheck = viewModel::refreshAgroConnection,
        onDismiss = onDismiss,
        vault = { VaultDoorPanel() }
    )
}
