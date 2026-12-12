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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedAlbum

/**
 * What you can do with a record, on a long press.
 *
 * The same shape as [PlaylistActionsSheet] deliberately: these are the same gesture on two kinds of
 * collection, and a user who has learned one should not have to learn the other.
 *
 * Every action is optional and absent when the screen cannot do it, rather than present and
 * disabled — a greyed-out row asks the user to work out why, and the answer is usually "this
 * backend does not do that", which is not something they can act on.
 */
@Composable
fun AlbumActionsSheet(
    album: UnifiedAlbum,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDismiss: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    CoverTintedSheet(artworkUrl = album.coverArtUrl, onDismissRequest = onDismiss) { animatedDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            val tracks = album.songCount.takeIf { it > 0 }
                ?.let { pluralStringResource(R.plurals.collection_track_count, it, it) }
            SheetHeader(
                artworkUrl = album.coverArtUrl,
                title = album.title,
                // "Radiohead · 2000 · 10 tracks", dropping whatever the source did not fill in.
                subtitle = listOfNotNull(
                    album.artist.takeIf { it.isNotBlank() },
                    album.year?.takeIf { it > 0 }?.toString(),
                    tracks
                ).joinToString(" · ")
            )

            val play = stringResource(R.string.action_play)
            val playNext = stringResource(R.string.action_play_next)
            val share = stringResource(R.string.action_share)
            val download = stringResource(R.string.track_action_download)
            val addToPlaylist = stringResource(R.string.action_add_to_playlist)
            val playlistCaption = stringResource(R.string.menu_caption_playlist)
            val addQueue = stringResource(R.string.common_add_queue)
            val queueCaption = stringResource(R.string.menu_caption_queue)
            val artist = stringResource(R.string.track_info_artist)

            // Every action closes the sheet after it runs.
            fun action(
                icon: ImageVector,
                label: String,
                emphasis: ActionEmphasis,
                caption: String? = null,
                detail: String? = null,
                run: () -> Unit
            ) = MenuAction(icon, label, emphasis, caption = caption, detail = detail) {
                run(); animatedDismiss()
            }
            val actions = buildList {
                add(action(Icons.Rounded.PlayArrow, play, ActionEmphasis.PRIMARY, run = onPlay))
                val next = Icons.AutoMirrored.Rounded.PlaylistAdd
                add(action(next, playNext, ActionEmphasis.SECONDARY, run = onPlayNext))
                // Always offered when present, unlike a track's share. An album link describes
                // the record rather than naming a server, so it works from a source that cannot
                // mint links at all — the local library included. See `ShareRepository.shareAlbum`.
                onShare?.let { add(action(Icons.Rounded.Share, share, ActionEmphasis.ICON, run = it)) }
                onDownload?.let { add(action(Icons.Rounded.Download, download, ActionEmphasis.ICON, run = it)) }
                onAddToPlaylist?.let {
                    add(action(Icons.Rounded.LibraryAdd, addToPlaylist, ActionEmphasis.ICON, playlistCaption, run = it))
                }
                val queue = Icons.AutoMirrored.Rounded.QueueMusic
                add(action(queue, addQueue, ActionEmphasis.ICON, queueCaption, run = onAddToQueue))
                onGoToArtist?.let {
                    add(action(Icons.Rounded.Person, artist, ActionEmphasis.TONAL, detail = album.artist, run = it))
                }
            }
            ActionButtonGroup(actions)
        }
    }
}
