package com.wander.android.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R

/** What an album's or a playlist's menu can do; a null action is one the screen cannot offer. */
internal class CollectionActions(
    val onPlay: () -> Unit,
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onAddToPlaylist: (() -> Unit)? = null,
    val onDownload: (() -> Unit)? = null,
    val onShare: (() -> Unit)? = null,
    /** Asks before it deletes, so choosing it does not close the menu by itself. */
    val onDelete: (() -> Unit)? = null,
    /** Opens the page of the artist the menu names; see [buildCollectionMenu]. */
    val onOpenArtist: (() -> Unit)? = null
)

/** Every label an album's or a playlist's menu shows, resolved once in composition. */
internal class CollectionMenuText(
    val play: String,
    val playNext: String,
    val queue: String,
    val playlist: String,
    val download: String,
    val downloadDetail: String,
    val share: String,
    val shareDetail: String,
    val delete: String,
    val deleteDetail: String
)

@Composable
internal fun albumMenuText() = collectionMenuText(R.string.album_menu_share_detail)

@Composable
internal fun playlistMenuText() = collectionMenuText(R.string.playlist_menu_share_detail)

@Composable
private fun collectionMenuText(@StringRes shareDetail: Int) = CollectionMenuText(
    play = stringResource(R.string.action_play),
    playNext = stringResource(R.string.action_play_next),
    queue = stringResource(R.string.action_queue),
    playlist = stringResource(R.string.track_menu_playlist),
    download = stringResource(R.string.track_action_download),
    downloadDetail = stringResource(R.string.album_menu_download_detail),
    share = stringResource(R.string.action_share),
    shareDetail = stringResource(shareDetail),
    delete = stringResource(R.string.common_delete_playlist),
    deleteDetail = stringResource(R.string.playlist_menu_delete_detail)
)

/**
 * An album's or a playlist's long-press menu, laid out like a track's: playing it, now or next,
 * queueing it and adding it to a playlist as the one row of tiles (and the bubble's icons), with
 * downloading, sharing and deleting folded under "More". [artist] becomes a chip under the title
 * when there is a page to open for it. Every action but deleting closes the menu with [dismiss].
 */
internal fun buildCollectionMenu(
    actions: CollectionActions,
    text: CollectionMenuText,
    artist: String?,
    dismiss: () -> Unit
): TrackMenu {
    fun closing(action: () -> Unit): () -> Unit = {
        action()
        dismiss()
    }
    val tiles = listOfNotNull(
        TrackMenuItem(Icons.Rounded.PlayArrow, text.play, onClick = closing(actions.onPlay)),
        TrackMenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, text.playNext, onClick = closing(actions.onPlayNext)),
        TrackMenuItem(Icons.AutoMirrored.Rounded.QueueMusic, text.queue, onClick = closing(actions.onAddToQueue)),
        actions.onAddToPlaylist?.let { TrackMenuItem(Icons.Rounded.LibraryAdd, text.playlist, onClick = closing(it)) }
    )
    val more = listOfNotNull(
        actions.onDownload?.let {
            TrackMenuItem(Icons.Rounded.Download, text.download, text.downloadDetail, onClick = closing(it))
        },
        actions.onShare?.let {
            TrackMenuItem(Icons.Rounded.Share, text.share, text.shareDetail, onClick = closing(it))
        },
        actions.onDelete?.let {
            TrackMenuItem(Icons.Rounded.Delete, text.delete, text.deleteDetail, danger = true, onClick = it)
        }
    )
    val links = listOfNotNull(
        actions.onOpenArtist?.takeIf { !artist.isNullOrBlank() }?.let {
            TrackMenuLink(label = artist.orEmpty(), album = false, onClick = closing(it))
        }
    )
    return TrackMenu(tiles = tiles, quick = tiles, place = emptyList(), more = more, links = links)
}
