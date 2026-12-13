package com.wander.android.ui.screens.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.repository.artistIdFor
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.ConfirmRequest
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.TrackActionsSheet
import com.wander.android.ui.components.rememberConfirmState
import com.wander.android.ui.components.selection.SelectedTrack
import com.wander.android.ui.components.selection.SelectionAction

/** The long-press sheet for one play in History, with Remove from history. */
@Composable
internal fun HistoryTrackActions(
    entry: HistoryTrack,
    viewModel: HistoryViewModel,
    addToPlaylist: AddToPlaylistController,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val track = entry.track
    TrackActionsSheet(
        track = track,
        isLiked = track.isLiked,
        onPlayNext = { viewModel.playNext(track) },
        onAddToQueue = { viewModel.addToQueue(track) },
        onStartRadio = { viewModel.startRadio(track) },
        onToggleLike = { viewModel.toggleLike(track) },
        // This one play, not every play of the track: the log is one row per listen.
        onRemove = { viewModel.removeEntry(entry) },
        removeLabel = stringResource(R.string.history_remove_entry),
        onOpenArtist = track.artist
            .takeIf { it.isNotBlank() }
            ?.let { { name -> onOpenArtist(name, track.artistIdFor(name)) } },
        onOpenAlbum = onOpenAlbum,
        onDismiss = onDismiss,
        onShare = null,
        onAddToPlaylist = if (addToPlaylist.canAdd(track)) {
            { addToPlaylist.open(track) }
        } else {
            null
        },
        onSelect = onSelect
    )
}

/** A play as a selection entry: keyed and removed by its log row, not by its track. */
internal fun HistoryTrack.selectionItem() = SelectedTrack("play_$historyId", track, historyId)

/** Remove from history, for a selection: each selected play, not every play of its track. */
internal fun historySelectionActions(viewModel: HistoryViewModel): List<SelectionAction> = listOf(
    SelectionAction(Icons.Rounded.Delete, R.string.history_remove_entry) { selected ->
        viewModel.removeEntries(selected.map { it.ref })
    }
)

/**
 * The header's Select and Clear history, as a small connected group. Clear stays behind a
 * confirmation: one tap from the header must not empty the log. Select starts a selection on the
 * newest play, the same selection a long press starts.
 */
@Composable
internal fun historyHeaderActions(onSelect: () -> Unit, onClear: () -> Unit): List<MenuAction> {
    val confirm = rememberConfirmState()
    val title = stringResource(R.string.history_clear_confirm_title)
    val message = stringResource(R.string.history_clear_confirm_message)
    val action = stringResource(R.string.history_clear_confirm_action)
    return listOf(
        MenuAction(
            icon = Icons.Rounded.CheckBox,
            label = stringResource(R.string.selection_select),
            emphasis = ActionEmphasis.ICON,
            onClick = onSelect
        ),
        MenuAction(
            icon = Icons.Rounded.DeleteSweep,
            label = stringResource(R.string.history_clear_all),
            emphasis = ActionEmphasis.DANGER,
            onClick = { confirm.ask(ConfirmRequest(title, message, action, onClear)) }
        )
    )
}
