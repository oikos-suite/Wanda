package com.wander.android.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedAlbum

/**
 * What you can do with a record, on a long press: the same menu as a track's and a playlist's, so
 * that a user who has learned one has learned them all. A long press on an album's card or row
 * lifts it and fans its arc out first ([TrackMenuLift]); "Everything" there, or opening it from
 * anywhere else, brings up the sheet.
 *
 * Every action is optional and absent when the screen cannot do it, rather than present and
 * disabled — a greyed-out row asks the user to work out why, and the answer is usually "this
 * backend does not do that", which is not something they can act on.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val opening = rememberMenuOpening(album.menuKey)
    val text = albumMenuText()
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
    val pressed = opening.pressed
    if (opening.arc && pressed != null) {
        TrackMenuLift(
            row = pressed,
            liked = false,
            onToggleLike = null,
            menu = menuFor,
            onMore = opening::more,
            onClosed = { opening.arcClosed(onDismiss) }
        )
    }
    if (!opening.sheet) return

    val count = album.songCount.takeIf { it > 0 }
        ?.let { pluralStringResource(R.plurals.collection_track_count, it, it) }
    WandaSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { animatedDismiss ->
        val menu = menuFor(animatedDismiss)
        MenuSheetBody(menu, info = null) {
            MenuHeader(
                artworkUrl = album.coverArtUrl,
                title = album.title,
                links = menu.links,
                // The artist as text only when there is no chip for them; the year and size after.
                lead = album.artist.takeIf { it.isNotBlank() && menu.links.isEmpty() },
                trail = listOfNotNull(album.year?.takeIf { it > 0 }?.toString(), count)
                    .joinToString(" · ")
                    .ifEmpty { null }
            )
        }
    }
}
