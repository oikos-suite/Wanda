package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * The row above the playlists: how many there are, as every Library list says, and one Add button
 * at its end, which opens New playlist and Import.
 *
 * Both used to be full-width buttons of their own under a switch, which took three rows before
 * the first playlist. Where no source can create playlists, the button is Import itself.
 */
@Composable
internal fun PlaylistToolbar(
    count: String?,
    canCreate: Boolean,
    onNewPlaylist: () -> Unit,
    onOpenImport: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 20.dp, end = 12.dp)
    ) {
        Text(
            text = count.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Box {
            FilledTonalButton(
                onClick = { if (canCreate) open = true else onOpenImport() },
                shapes = ButtonDefaults.shapes()
            ) {
                Icon(if (canCreate) Icons.Rounded.Add else Icons.Rounded.Download, contentDescription = null)
                Text(
                    text = stringResource(if (canCreate) R.string.library_playlists_add else R.string.common_import),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.common_new_playlist)) },
                    leadingIcon = { Icon(Icons.Rounded.LibraryAdd, contentDescription = null) },
                    onClick = {
                        open = false
                        onNewPlaylist()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.common_import)) },
                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    onClick = {
                        open = false
                        onOpenImport()
                    }
                )
            }
        }
    }
}
