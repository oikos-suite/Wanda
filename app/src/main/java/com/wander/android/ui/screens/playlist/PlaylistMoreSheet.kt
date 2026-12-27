package com.wander.android.ui.screens.playlist

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PageActionsSheet

@Composable
internal fun PlaylistMoreSheet(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    actions: PlaylistMoreActions,
    onDismiss: () -> Unit
) {
    val isShared = actions.share.sharedWith != null
    PageActionsSheet(
        artworkUrl = artworkUrl,
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
        actions = listOfNotNull(
            MenuAction(
                Icons.AutoMirrored.Rounded.PlaylistAdd,
                stringResource(R.string.action_play_next),
                ActionEmphasis.PRIMARY,
                onClick = actions.onPlayNext
            ),
            MenuAction(
                Icons.AutoMirrored.Rounded.QueueMusic,
                stringResource(R.string.common_add_queue),
                ActionEmphasis.SECONDARY,
                onClick = actions.onQueue
            ),
            actions.share.onShare?.let {
                MenuAction(
                    if (isShared) Icons.Rounded.CloudDone else Icons.Rounded.Share,
                    stringResource(if (isShared) R.string.playlist_shared_on_agro else R.string.action_share),
                    onClick = it
                )
            },
            actions.onReorder?.let {
                MenuAction(Icons.Rounded.SwapVert, stringResource(R.string.playlist_reorder_songs), onClick = it)
            },
            actions.onEditDetails?.let {
                MenuAction(Icons.Rounded.Edit, stringResource(R.string.playlist_edit_details), onClick = it)
            },
            actions.share.onConvert?.let {
                MenuAction(Icons.Rounded.LibraryAdd, stringResource(R.string.playlist_convert_action), onClick = it)
            },
            actions.share.onExport?.let {
                MenuAction(Icons.Rounded.FileUpload, stringResource(R.string.playlist_export_m3u), onClick = it)
            }
        )
    )
}
