package com.wander.android.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.screens.social.JamViewModel

/**
 * What you can do with a track, on long press.
 *
 * Everything here was previously reachable only by playing the track first and then finding the
 * control in the player — or, for queueing, not at all. Actions the track's source cannot perform
 * are absent rather than present-and-disabled: a source never advertises a feature it lacks.
 *
 * There is no "play now": tapping the row already does exactly that, and the long press is for
 * everything tapping *cannot* do.
 *
 * The same absence rule covers offline: when the track cannot be played without a network, the
 * actions that would queue it are gone rather than present and doomed.
 *
 * Laid out light: a header holding the heart and the ways to the artist and the album, one row of
 * tiles, a row for the track's place in its list, and everything less frequent folded under
 * "More" — see [buildTrackMenu] for what goes where. A long press on a row first lifts the row and
 * opens a bubble of icons under it ([TrackMenuBubble]); its "More" brings up this sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsSheet(
    track: UnifiedTrack,
    isLiked: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: (() -> Unit)?,
    onToggleLike: (() -> Unit)?,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
    /** Null unless the track's source can publish a public link — see `SourceCapabilities.share`. */
    onShare: (() -> Unit)? = null,
    /**
     * Null unless the track's source can be written to — see `SourceCapabilities.playlistWrite`.
     * Unlike the queue actions this survives offline: the write is worth attempting whether or not
     * the track itself would play right now.
     */
    onAddToPlaylist: (() -> Unit)? = null,
    /** Told what to say once a drop has been sent, or failed to be. */
    onDropSent: (String) -> Unit = {},
    /**
     * Opens the artist's page. Null when the track names no artist — there is nowhere to go.
     *
     * Every screen that shows a track shows this sheet, so this is the way to an artist from
     * anywhere: a queue, a search result, a shelf on Home. Previously the only route in was
     * tapping the name on the full player, which meant the track had to be the one playing.
     *
     * Given the name to open: a track credited to several artists offers each of them.
     */
    onOpenArtist: ((String) -> Unit)? = null,
    /**
     * Opens the track's album, given its id. Offered only when the track names an album — see
     * [UnifiedTrack.albumId] — so callers pass it wherever they can navigate, without checking.
     */
    onOpenAlbum: ((String) -> Unit)? = null,
    /** Forgets how far into an episode the listener got. Null for anything but a podcast episode. */
    onResetProgress: (() -> Unit)? = null,
    /** What [onRemove] is called, when it removes from something other than the queue. */
    removeLabel: String? = null,
    /** Reorders a playlist the caller may rearrange; null at either end, or when it may not. */
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    /** Starts selection mode on the list behind the sheet, with this track selected. */
    onSelect: (() -> Unit)? = null
) {
    val playable = track.isPlayableNow()
    // Held here and flipped optimistically: callers pass the track as it was when the menu opened,
    // so their `isLiked` would never reflect a toggle made from inside it.
    var liked by remember(track.id) { mutableStateOf(isLiked) }
    // Opened by a long press on a row, the menu starts as a bubble over that row, lifted out of
    // its list; "More" then brings up the sheet. Opened from anywhere else, it is the sheet at once.
    val anchor = LocalTrackMenuAnchor.current
    val pressedRow = remember(track.id, anchor) { anchor?.claim(track.id) }
    var bubbleOpen by remember(track.id) { mutableStateOf(pressedRow != null) }
    var sheetOpen by remember(track.id) { mutableStateOf(pressedRow == null) }
    val resetProgress = stringResource(R.string.podcasts_reset_progress)

    // Resolved here rather than passed in by each caller. This sheet is opened from a dozen
    // screens, and threading a jam callback through all of them would mean the action quietly
    // missing wherever one was forgotten — which is how it shipped with no way to add a track at
    // all. Shown only while actually in a jam, since otherwise there is nowhere for it to go.
    val jamViewModel: JamViewModel = hiltViewModel()
    val jamState by jamViewModel.state.collectAsStateWithLifecycle()

    // Resolved here for the same reason the jam view model is: this sheet opens from a dozen
    // screens, and threading a callback through all of them is how an action ends up missing from
    // whichever one was forgotten.
    val dropFriends by hiltViewModel<DropToFriendViewModel>().friends.collectAsStateWithLifecycle()
    var pickingFriend by remember { mutableStateOf(false) }
    var choosingShare by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<ConfirmRequest?>(null) }
    val downloads = rememberTrackSheetDownloads(track) { confirming = it }

    // A destructive entry replaces the sheet with its confirmation, and either answer closes both.
    confirming?.let { request ->
        ConfirmDialog(request, onDismiss = {
            confirming = null
            onDismiss()
        })
        return
    }
    val resetTitle = stringResource(R.string.confirm_reset_progress_title)
    val resetMessage = stringResource(R.string.confirm_reset_progress_message, track.title)
    val askResetProgress = onResetProgress?.let { reset ->
        { confirming = ConfirmRequest(resetTitle, resetMessage, resetProgress, reset) }
    }

    if (choosingShare) {
        ShareChooserSheet(
            subject = track.title,
            onShareLink = {
                choosingShare = false
                onShare?.invoke()
                onDismiss()
            },
            onSendToFriend = {
                choosingShare = false
                pickingFriend = true
            }.takeIf { dropFriends.isNotEmpty() },
            onDismiss = {
                choosingShare = false
                onDismiss()
            }
        )
        return
    }

    if (pickingFriend) {
        DropToFriendSheet(
            track = track,
            onDismiss = {
                pickingFriend = false
                onDismiss()
            },
            onSent = onDropSent
        )
        return
    }

    val text = trackMenuText(removeLabel)
    val toggleLike = onToggleLike?.let { toggle ->
        {
            liked = !liked
            toggle()
        }
    }
    val menuFor: (dismiss: () -> Unit) -> TrackMenu = { dismiss ->
        buildTrackMenu(
            track = track,
            state = TrackActionState(
                playable = playable,
                hasDropFriends = dropFriends.isNotEmpty(),
                jamState = jamState
            ),
            text = text,
            callbacks = TrackActionCallbacks(
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onShare = onShare,
                onAddToPlaylist = onAddToPlaylist,
                onStartRadio = onStartRadio,
                onOpenArtist = onOpenArtist,
                onOpenAlbum = onOpenAlbum,
                onRemove = onRemove,
                onDownload = downloads.download,
                onRemoveDownload = downloads.remove,
                confirmsRemoveDownload = downloads.removeAsks,
                onResetProgress = askResetProgress,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onSelect = onSelect
            ),
            suggestToJam = { jamViewModel.suggest(track) },
            sheet = TrackActionSheetFlow(
                onPickFriend = { pickingFriend = true },
                onChooseShare = { choosingShare = true },
                animatedDismiss = dismiss
            )
        )
    }

    if (bubbleOpen && pressedRow != null) {
        TrackMenuBubble(
            track = track,
            row = pressedRow,
            liked = liked,
            onToggleLike = toggleLike,
            menu = menuFor,
            onMore = { sheetOpen = true },
            onClosed = {
                bubbleOpen = false
                if (!sheetOpen) onDismiss()
            }
        )
    }
    if (!sheetOpen) return

    WandaSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { animatedDismiss ->
        TrackMenuSheetBody(menu = menuFor(animatedDismiss), track = track, liked = liked, onToggleLike = toggleLike)
    }
}
