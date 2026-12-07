package com.wander.android.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.nameRes

/**
 * What you can do with a playlist, on a long press: the same menu as a track's and an album's. A
 * long press on a playlist's row lifts it and fans its arc out first ([TrackMenuLift]); "Everything"
 * there, or opening it from anywhere else, brings up the sheet, where deleting waits under "More".
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val opening = rememberMenuOpening(playlist.menuKey)
    var confirmingDelete by remember { mutableStateOf(false) }
    if (confirmingDelete && onDelete != null) {
        // A Wanda playlist exists only here; a backend's is deleted on the server too. Either way
        // there is no undo, so the sheet gives way to the question and either answer closes it.
        ConfirmDialog(
            title = stringResource(R.string.confirm_delete_playlist_title, playlist.name),
            message = stringResource(
                if (playlist.source == SourceType.LOCAL) {
                    R.string.confirm_delete_playlist_local
                } else {
                    R.string.confirm_delete_playlist_remote
                },
                stringResource(playlist.source.nameRes)
            ),
            confirmLabel = stringResource(R.string.common_delete_playlist),
            onConfirm = onDelete,
            onDismiss = onDismiss
        )
        return
    }

    val text = playlistMenuText()
    val actions = CollectionActions(
        onPlay = onPlay,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        onAddToPlaylist = onAddToPlaylist,
        onShare = onShare,
        onDelete = onDelete?.let { { confirmingDelete = true } }
    )
    val menuFor = { dismiss: () -> Unit -> buildCollectionMenu(actions, text, artist = null, dismiss = dismiss) }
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

    val lead = listOfNotNull(
        stringResource(playlist.source.nameRes),
        playlist.songCount.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.collection_track_count, it, it) }
    ).joinToString(" · ")
    WandaSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { animatedDismiss ->
        val menu = menuFor(animatedDismiss)
        MenuSheetBody(menu, info = null) {
            MenuHeader(artworkUrl = playlist.coverArtUrl, title = playlist.name, links = menu.links, lead = lead)
        }
    }
}
