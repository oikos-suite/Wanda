package com.wander.android.ui.screens.artist

import androidx.compose.runtime.Composable
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.AlbumActionsSheet
import com.wander.android.ui.components.TrackActionsSheet
import com.wander.android.ui.components.rememberAlbumDownload

@Composable
internal fun ArtistTrackActions(
    track: UnifiedTrack,
    viewModel: ArtistViewModel,
    addToPlaylist: AddToPlaylistController,
    onDismiss: () -> Unit
) {
    TrackActionsSheet(
        track = track,
        isLiked = track.isLiked,
        onPlayNext = { viewModel.playNext(track) },
        onAddToQueue = { viewModel.addToQueue(track) },
        onStartRadio = { viewModel.startRadio(track) },
        onToggleLike = { viewModel.toggleLike(track) },
        onRemove = null,
        onDismiss = onDismiss,
        onShare = if (viewModel.canShare(track)) {
            { viewModel.share(track) }
        } else {
            null
        },
        onAddToPlaylist = if (addToPlaylist.canAdd(track)) {
            { addToPlaylist.open(track) }
        } else {
            null
        }
    )
}

@Composable
internal fun ArtistAlbumActions(
    album: UnifiedAlbum,
    viewModel: ArtistViewModel,
    addToPlaylist: AddToPlaylistController,
    onDismiss: () -> Unit
) {
    AlbumActionsSheet(
        album = album,
        onPlay = {
            viewModel.playAlbum(album)
            onDismiss()
        },
        onPlayNext = {
            viewModel.playAlbumNext(album)
            onDismiss()
        },
        onAddToQueue = {
            viewModel.addAlbumToQueue(album)
            onDismiss()
        },
        onDismiss = onDismiss,
        // No `canShare` gate: an album link describes the record rather than naming a server.
        onShare = { viewModel.shareAlbum(album) },
        onDownload = rememberAlbumDownload(album),
        onAddToPlaylist = {
            viewModel.getAlbumTracks(album) { tracks ->
                addToPlaylist.openForTracks(tracks, album.source)
            }
            onDismiss()
        }
    )
}
