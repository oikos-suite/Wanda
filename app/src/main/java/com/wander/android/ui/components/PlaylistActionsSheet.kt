package com.wander.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.nameRes

@Composable
fun PlaylistActionsSheet(
    playlist: UnifiedPlaylist,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDismiss: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    var confirmingDelete by remember { mutableStateOf(false) }
    // A Wanda playlist exists only here; a backend's is deleted on the server too. Either way there
    // is no undo, so the sheet turns into the question and either answer closes it.
    val deleteRequest = onDelete?.let { delete ->
        ConfirmRequest(
            title = stringResource(R.string.confirm_delete_playlist_title, playlist.name),
            message = stringResource(
                if (playlist.source == SourceType.LOCAL) {
                    R.string.confirm_delete_playlist_local
                } else {
                    R.string.confirm_delete_playlist_remote
                },
                stringResource(playlist.source.nameRes)
            ),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = delete,
            icon = Icons.Rounded.Delete
        )
    }

    CoverTintedSheet(artworkUrl = playlist.coverArtUrl, onDismissRequest = onDismiss) { animatedDismiss ->
        ConfirmInPlace(asking = deleteRequest?.takeIf { confirmingDelete }, onAnswered = animatedDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp)
            ) {
                SheetHeader(
                    artworkUrl = playlist.coverArtUrl,
                    title = playlist.name,
                    subtitle = listOfNotNull(
                        stringResource(playlist.source.nameRes),
                        playlist.songCount.takeIf { it > 0 }
                            ?.let { pluralStringResource(R.plurals.collection_track_count, it, it) }
                    ).joinToString(" · ")
                )

                val play = stringResource(R.string.action_play)
                val playNext = stringResource(R.string.action_play_next)
                val addQueue = stringResource(R.string.common_add_queue)
                val addToPlaylist = stringResource(R.string.action_add_to_playlist)
                val playlistCaption = stringResource(R.string.menu_caption_playlist)
                val queueCaption = stringResource(R.string.menu_caption_queue)
                val share = stringResource(R.string.action_share)
                val delete = stringResource(R.string.common_delete_playlist)
                ActionButtonGroup(
                    actions = buildList {
                        add(
                            MenuAction(Icons.Rounded.PlayArrow, play, ActionEmphasis.PRIMARY) {
                                onPlay(); animatedDismiss()
                            }
                        )
                        add(
                            MenuAction(Icons.AutoMirrored.Rounded.PlaylistAdd, playNext, ActionEmphasis.SECONDARY) {
                                onPlayNext(); animatedDismiss()
                            }
                        )
                        onShare?.let {
                            add(MenuAction(Icons.Rounded.Share, share, ActionEmphasis.ICON) { it(); animatedDismiss() })
                        }
                        onAddToPlaylist?.let {
                            val icon = Icons.Rounded.LibraryAdd
                            add(
                                MenuAction(icon, addToPlaylist, ActionEmphasis.ICON, caption = playlistCaption) {
                                    it(); animatedDismiss()
                                }
                            )
                        }
                        val queue = Icons.AutoMirrored.Rounded.QueueMusic
                        add(
                            MenuAction(queue, addQueue, ActionEmphasis.ICON, caption = queueCaption) {
                                onAddToQueue(); animatedDismiss()
                            }
                        )
                        onDelete?.let {
                            add(
                                MenuAction(Icons.Rounded.Delete, delete, ActionEmphasis.DANGER) {
                                    confirmingDelete = true
                                }
                            )
                        }
                    }
                )
            }
        }
    }
}
