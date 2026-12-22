package com.wander.android.ui.screens.library

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.ui.components.WandaDialog
import com.wander.android.ui.components.addressKeyboard

/** Asks for a feed address. The repository decides whether it is one; this only needs it non-empty. */
@Composable
internal fun AddPodcastDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    val submit = {
        if (url.isNotBlank()) {
            onConfirm(url)
            onDismiss()
        }
    }

    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.podcasts_add)) },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                singleLine = true,
                keyboardOptions = addressKeyboard(),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                label = { Text(stringResource(R.string.podcasts_add_hint)) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = submit,
                enabled = url.isNotBlank(),
                shapes = ButtonDefaults.shapes()
            ) { Text(stringResource(R.string.podcasts_add_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
