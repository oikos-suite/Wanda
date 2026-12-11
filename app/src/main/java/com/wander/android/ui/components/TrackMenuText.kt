package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R

/** Every label the track menu shows, resolved once in composition by [trackMenuText]. */
internal class TrackMenuText(
    val playNext: String,
    val queue: String,
    val playlist: String,
    val radio: String,
    val download: String,
    val removeDownload: String,
    val share: String,
    val select: String,
    val resetProgress: String,
    val moveUp: String,
    val moveDown: String,
    val remove: String,
    val jamSuggest: String,
    val jamAdd: String,
    /** The album chip's label when the track names an album id but no album title. */
    val album: String
)

/** [removeLabel] names what removing does when it removes from something other than the queue. */
@Composable
internal fun trackMenuText(removeLabel: String?) = TrackMenuText(
    playNext = stringResource(R.string.action_play_next),
    queue = stringResource(R.string.action_queue),
    playlist = stringResource(R.string.track_menu_playlist),
    radio = stringResource(R.string.menu_radio),
    download = stringResource(R.string.track_action_download),
    removeDownload = stringResource(R.string.track_action_remove_download),
    share = stringResource(R.string.action_share),
    select = stringResource(R.string.selection_select),
    resetProgress = stringResource(R.string.podcasts_reset_progress),
    moveUp = stringResource(R.string.action_move_up),
    moveDown = stringResource(R.string.action_move_down),
    remove = removeLabel ?: stringResource(R.string.action_remove_from_queue),
    jamSuggest = stringResource(R.string.jam_action_suggest),
    jamAdd = stringResource(R.string.jam_action_add),
    album = stringResource(R.string.track_info_album)
)
