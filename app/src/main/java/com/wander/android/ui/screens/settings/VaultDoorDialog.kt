package com.wander.android.ui.screens.settings

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(door.title)) },
        text = { VaultDoorContent(door, viewModel) },
        confirmButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
