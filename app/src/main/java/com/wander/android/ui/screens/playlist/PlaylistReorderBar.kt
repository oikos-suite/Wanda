package com.wander.android.ui.screens.playlist

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.PageInset

/** Over the rows while they can be dragged: what to do with them, and the way out of it. */
@Composable
internal fun PlaylistReorderBar(onDone: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = PageInset, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.playlist_reorder_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Button(onClick = onDone, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.playlist_reorder_done))
        }
    }
}
