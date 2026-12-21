package com.wander.android.ui.screens.library.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.artistIdFor
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.ConfirmRequest
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.TrackActionsSheet
import com.wander.android.ui.components.rememberConfirmState
import com.wander.android.ui.components.selection.SelectedTrack
import com.wander.android.ui.components.selection.SelectionAction

/** What a long press in History is about: a track, and the one play of it that was pressed, if it was one. */
internal class HistoryPress(val track: UnifiedTrack, val entry: HistoryTrack? = null)

/** The long-press sheet in History; for one play, with Remove from history and Select. */
@Composable
internal fun HistoryTrackActions(
    press: HistoryPress,
    viewModel: HistoryViewModel,
    addToPlaylist: AddToPlaylistController,
    onOpenArtist: (String, String?) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onSelect: (HistoryTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val track = press.track
    TrackActionsSheet(
        track = track,
        isLiked = track.isLiked,
        onPlayNext = { viewModel.playNext(track) },
        onAddToQueue = { viewModel.addToQueue(track) },
        onStartRadio = { viewModel.startRadio(track) },
        onToggleLike = { viewModel.toggleLike(track) },
        // This one play, not every play of the track: the log is one row per listen.
        onRemove = press.entry?.let { { viewModel.removeEntry(it) } },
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
        onSelect = press.entry?.let { { onSelect(it) } }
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
 * What the bar offers at [level]: on a day's page, to start a selection on its newest play, the same
 * selection a long press starts; over the calendar, to clear the whole history, behind a
 * confirmation, since one tap must not empty the log.
 */
@Composable
internal fun historyBarActions(level: HistoryLevel, onSelect: (() -> Unit)?, onClear: () -> Unit): List<MenuAction> {
    val confirm = rememberConfirmState()
    val title = stringResource(R.string.history_clear_confirm_title)
    val message = stringResource(R.string.history_clear_confirm_message)
    val action = stringResource(R.string.history_clear_confirm_action)
    if (level == HistoryLevel.DAY) {
        val select = stringResource(R.string.selection_select)
        return listOfNotNull(
            onSelect?.let {
                MenuAction(Icons.Rounded.CheckBox, select, ActionEmphasis.ICON, onClick = it)
            }
        )
    }
    return listOf(
        MenuAction(
            icon = Icons.Rounded.DeleteSweep,
            label = stringResource(R.string.history_clear_all),
            emphasis = ActionEmphasis.ICON,
            onClick = { confirm.ask(ConfirmRequest(title, message, action, onClear)) }
        )
    )
}
