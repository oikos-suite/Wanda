package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.WandaDialog
import com.wander.android.ui.components.addressKeyboard
import com.wander.android.ui.components.text

/** Where the home address is typed, changed or removed. */
@Composable
internal fun HomeAddressDialog(
    editor: HomeAddressEditor,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val canSave = editor.text.isNotBlank() && !editor.isSaving
    WandaDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_address_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.home_address_message))
                OutlinedTextField(
                    value = editor.text,
                    onValueChange = onTextChange,
                    label = { Text(stringResource(R.string.home_address_title)) },
                    placeholder = { Text(stringResource(R.string.home_address_example)) },
                    supportingText = when {
                        editor.error != null -> { { Text(editor.error.text()) } }
                        editor.isSaving -> { { Text(stringResource(R.string.home_address_checking)) } }
                        else -> null
                    },
                    isError = editor.error != null,
                    readOnly = editor.isSaving,
                    singleLine = true,
                    keyboardOptions = addressKeyboard(),
                    keyboardActions = KeyboardActions(onDone = { if (canSave) onSave() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = canSave, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.settings_save))
            }
        },
        dismissButton = {
            if (editor.canRemove) {
                TextButton(onClick = onRemove, enabled = !editor.isSaving, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.common_remove))
                }
            } else {
                TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        }
    )
}
