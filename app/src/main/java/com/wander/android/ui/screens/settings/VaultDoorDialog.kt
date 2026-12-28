package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.WandaDialog

/**
 * Opens the vault on a phone that was paired without its key.
 *
 * Whoever shows it does so only while the key is missing, so it goes by itself once it is not.
 */
@Composable
internal fun VaultDoorDialog(onDismiss: () -> Unit, viewModel: VaultDoorViewModel = hiltViewModel()) {
    val door by viewModel.door.collectAsStateWithLifecycle()
    VaultDoorDialog(door, onDismiss) { VaultDoorContent(door, viewModel) }
}

/** The [content] scrolls: in large type, or on a phone held sideways, the code's own button is below the screen. */
@Composable
internal fun VaultDoorDialog(door: VaultDoor, onDismiss: () -> Unit, content: @Composable () -> Unit) = WandaDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(door.title)) },
    text = { Box(Modifier.verticalScroll(rememberScrollState())) { content() } },
    confirmButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.common_cancel))
        }
    }
)
