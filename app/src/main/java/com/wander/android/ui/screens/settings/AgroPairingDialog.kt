package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroAuthError
import com.wander.android.ui.components.WandaDialog

/**
 * Whether the dialog is signing in with kolbxyz, with a passphrase to an existing account, or
 * making a new one. The last two are for servers that keep accounts of their own.
 */
internal enum class AgroPairingMode { KOLBXYZ, PAIR, CREATE }

/**
 * Signing in to Agro: with kolbxyz where the server does, or else manual entry for a server, and
 * signup for one that accepts strangers.
 *
 * Manual entry exists because the pairing QR carries whatever address the dashboard was serving
 * itself on, which is wrong whenever that is `localhost` or an address the phone cannot route to —
 * a server behind a reverse proxy on its own domain is the normal case, not an edge one.
 *
 * The dialog no longer closes itself on success. It used to, on the reasoning that the row behind
 * it reported the connection; but that row reports the same thing whether the token works or not,
 * so a successful pairing produced no confirmation anywhere. Now it says so, and the user closes it.
 */
@Composable
internal fun AgroPairingDialog(
    state: AgroPairingState,
    offer: KolbxyzOffer,
    defaultServer: String,
    onKolbxyz: (server: String) -> Unit,
    onPair: (server: String, username: String, passphrase: String) -> Unit,
    onSignUp: (server: String, username: String, inviteCode: String) -> Unit,
    onRecheck: () -> Unit,
    onDismiss: () -> Unit,
    vault: @Composable () -> Unit
) {
    var chosen by rememberSaveable { mutableStateOf(AgroPairingMode.KOLBXYZ) }
    val mode = if (offer is KolbxyzOffer.None && chosen == AgroPairingMode.KOLBXYZ) AgroPairingMode.PAIR else chosen
    var server by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var passphrase by rememberSaveable { mutableStateOf("") }
    var inviteCode by rememberSaveable { mutableStateOf("") }

    val busy = state is AgroPairingState.Connecting
    val resolvedServer = server.ifBlank { defaultServer }
    // A rate limit is the one failure where trying again immediately is guaranteed to fail too.
    val throttled = (state as? AgroPairingState.Failed)?.error is AgroAuthError.RateLimited

    WandaDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                when {
                    state is AgroPairingState.Paired -> stringResource(R.string.agro_pairing_title_connected)
                    state is AgroPairingState.Registered -> stringResource(R.string.agro_pairing_title_registered)
                    mode == AgroPairingMode.CREATE -> stringResource(R.string.agro_pairing_title_create)
                    else -> stringResource(R.string.agro_pairing_title_pair)
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                when (state) {
                    is AgroPairingState.Paired -> {
                        AgroPairedMessage(state)
                        // A passphrase opens the vault as it signs in. A passkey cannot.
                        if (state.withKolbxyz) vault()
                    }
                    is AgroPairingState.Registered -> AgroRegisteredMessage(
                        signup = state.signup,
                        server = resolvedServer
                    )

                    else -> if (mode == AgroPairingMode.KOLBXYZ) {
                        KolbxyzPairingForm(offer = offer, state = state, onKolbxyz = onKolbxyz)
                    } else {
                        AgroPairingForm(
                            mode = mode,
                            server = server,
                            username = username,
                            passphrase = passphrase,
                            inviteCode = inviteCode,
                            enabled = !busy,
                            defaultServer = defaultServer,
                            state = state,
                            onServerChange = { server = it },
                            onUsernameChange = { username = it },
                            onPassphraseChange = { passphrase = it },
                            onInviteCodeChange = { inviteCode = it },
                            onKolbxyz = { onKolbxyz(resolvedServer) },
                            onModeChange = { chosen = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is AgroPairingState.Paired -> TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.action_done))
                }

                is AgroPairingState.Registered -> TextButton(
                    onClick = {
                        // The passphrase was just minted here, so pairing needs nothing typed.
                        passphrase = state.signup.passphrase
                        username = state.signup.username
                        onPair(resolvedServer, state.signup.username, state.signup.passphrase)
                    },
                    // A queued account cannot log in yet; offering the button would only produce
                    // an error the previous screen already explained.
                    enabled = !state.signup.isPending,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(
                        stringResource(
                            if (state.signup.isPending) {
                                R.string.agro_pairing_waiting_approval
                            } else {
                                R.string.agro_pairing_pair_this_device
                            }
                        )
                    )
                }

                else -> if (mode == AgroPairingMode.KOLBXYZ) {
                    CancelButton(onClick = onDismiss, enabled = !busy)
                } else {
                    TextButton(
                        onClick = {
                            if (mode == AgroPairingMode.CREATE) {
                                onSignUp(resolvedServer, username, inviteCode)
                            } else {
                                onPair(resolvedServer, username, passphrase)
                            }
                        },
                        enabled = !busy && !throttled && username.isNotBlank() &&
                            (mode == AgroPairingMode.CREATE || passphrase.isNotBlank()),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(
                            when {
                                busy -> stringResource(R.string.agro_pairing_connecting)
                                mode == AgroPairingMode.CREATE -> stringResource(R.string.agro_pairing_create_account)
                                else -> stringResource(R.string.agro_pairing_pair)
                            }
                        )
                    }
                }
            }
        },
        dismissButton = {
            // "Check again" is the only useful move while an account waits for approval: nothing
            // about what was typed is wrong, so re-submitting the form would be theatre.
            when {
                (state as? AgroPairingState.Failed)?.error is AgroAuthError.NotActive ->
                    TextButton(onClick = onRecheck, enabled = !busy, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(R.string.settings_check_again))
                    }

                mode == AgroPairingMode.KOLBXYZ && state !is AgroPairingState.Paired ->
                    TextButton(
                        onClick = { chosen = AgroPairingMode.PAIR },
                        enabled = !busy,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(stringResource(R.string.kolbxyz_another_server))
                    }

                else -> CancelButton(onClick = onDismiss, enabled = !busy)
            }
        }
    )
}

@Composable
private fun CancelButton(onClick: () -> Unit, enabled: Boolean) {
    TextButton(onClick = onClick, enabled = enabled, shapes = ButtonDefaults.shapes()) {
        Text(stringResource(R.string.common_cancel))
    }
}
