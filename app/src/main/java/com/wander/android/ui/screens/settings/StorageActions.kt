package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction

/**
 * Storage's two one-off actions as the menus' connected pair, under the section's rows: download
 * the liked tracks now, wide and in the primary colour, and clear the streaming cache in the error
 * colour, still confirmed by its dialog. What the cache holds is written under them, where the
 * row that cleared it used to say it.
 */
@Composable
internal fun StorageActions(
    cacheInUse: String,
    onDownloadLiked: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val download = MenuAction(
        icon = Icons.Rounded.Download,
        label = stringResource(R.string.settings_download_liked_tracks_now),
        emphasis = ActionEmphasis.PRIMARY,
        caption = stringResource(R.string.settings_download_liked_short),
        onClick = onDownloadLiked
    )
    val clear = MenuAction(
        icon = Icons.Rounded.DeleteSweep,
        label = stringResource(R.string.settings_clear_streaming_cache),
        emphasis = ActionEmphasis.DANGER,
        caption = stringResource(R.string.settings_clear_cache_short),
        onClick = onClearCache
    )
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp)) {
        ConnectedGroup(
            actions = listOf(download, clear),
            size = ConnectedSize.FOOT,
            weights = listOf(DOWNLOAD_WEIGHT, 1f),
            text = { it.caption ?: it.label },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = cacheInUse,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp)
        )
    }
}

/** Download is the action the section is usually opened for, so it takes the larger share. */
private const val DOWNLOAD_WEIGHT = 1.6f
