package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedAlbum

/**
 * What you can do with a record, on a long press: the same menu as a track's and a playlist's, so
 * that a user who has learned one has learned them all, rising as a [LivingSheet]: from a long
 * press on an album's card or row, its cover flies up into the sheet's header.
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
    /**
     * Always offered when present, unlike a track's share. An album link describes the record
     * rather than naming a server, so it works from a source that cannot mint links at all — the
     * local library included. See `ShareRepository.shareAlbum`.
     */
    onShare: (() -> Unit)? = null
) {
    val pressed = rememberPressedRow(album.menuKey)
    val text = collectionMenuText()
    val actions = CollectionActions(
        onPlay = onPlay,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        onAddToPlaylist = onAddToPlaylist,
        onDownload = onDownload,
        onShare = onShare,
        onOpenArtist = onGoToArtist
    )
    val menuFor = { dismiss: () -> Unit -> buildCollectionMenu(actions, text, album.artist, dismiss) }
    val count = album.songCount.takeIf { it > 0 }
        ?.let { pluralStringResource(R.plurals.collection_track_count, it, it) }
    val year = album.year?.takeIf { it > 0 }?.toString()
    val line = listOfNotNull(album.artist.takeIf { it.isNotBlank() }, year, count).joinToString(" · ").ifEmpty { null }
    LivingSheet(pressed = pressed, artworkUrl = album.coverArtUrl, onDismissRequest = onDismiss) { dismiss ->
        val menu = menuFor(dismiss)
        MenuSheetBody(menu, info = null) {
            MenuHeader(
                artworkUrl = album.coverArtUrl,
                title = album.title,
                line = line,
                links = menu.links
            )
        }
    }
}
