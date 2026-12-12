package com.wander.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.selection.RowSwipeActions
import com.wander.android.ui.components.selection.TrackSwipeSteps
import com.wander.android.ui.screens.social.JamUiState
import com.wander.android.ui.theme.WanderTheme

/**
 * A playlist's real track rows, each in its real swipe, with the real long-press menu over
 * whichever one is held, offering what a playlist's does — what the gesture screenshots film. The
 * rows' actions do nothing, since only how they look is filmed; the page around them is a plain
 * title, not a whole screen.
 */
@Composable
internal fun GestureShotPage(
    held: MutableState<UnifiedTrack?>,
    rows: MutableMap<String, Rect>,
    anchor: TrackMenuAnchor
) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        val blur = remember { BackdropBlurController() }
        CompositionLocalProvider(LocalTrackMenuAnchor provides anchor, LocalBackdropBlur provides blur) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().backdropBlur(enabled = true) { blur.amount() }) {
                    Column(Modifier.padding(top = 48.dp)) {
                        Text(
                            text = "Late night drive",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                        GestureShotTracks.forEach { track -> ShotRow(track, held, rows) }
                    }
                }
                held.value?.let { track -> ShotMenu(track, inPlaylist = true) { held.value = null } }
            }
        }
    }
}

@Composable
private fun ShotRow(track: UnifiedTrack, held: MutableState<UnifiedTrack?>, rows: MutableMap<String, Rect>) {
    TrackSwipeSteps(
        track = track,
        liked = false,
        enabled = true,
        actions = RowSwipeActions(playNext = {}, queue = {}, like = { _, _ -> }, playlist = {}),
        modifier = Modifier.onGloballyPositioned { rows[track.id] = it.boundsInWindow() }
    ) {
        TrackRow(track = track, onPlay = {}, onLongPress = { held.value = track })
    }
}

/**
 * The menu a long press opens, as `TrackActionsSheet` opens it: the bubble over the lifted row,
 * whose "More" brings up the sheet, or the sheet at once when no row was lifted. [inPlaylist] adds
 * what a playlist's rows offer: moving the track and taking it out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShotMenu(track: UnifiedTrack, inPlaylist: Boolean = false, onClosed: () -> Unit) {
    val opening = rememberMenuOpening(track.menuKey)
    val text = trackMenuText(removeLabel = stringResource(R.string.action_remove_from_playlist).takeIf { inPlaylist })
    val menuFor: (() -> Unit) -> TrackMenu = { dismiss ->
        buildTrackMenu(
            track = track,
            state = TrackActionState(playable = true, hasDropFriends = false, jamState = JamUiState()),
            text = text,
            callbacks = shotCallbacks(inPlaylist),
            suggestToJam = {},
            sheet = TrackActionSheetFlow(onPickFriend = {}, onChooseShare = {}, animatedDismiss = dismiss)
        )
    }
    val pressed = opening.pressed
    if (opening.bubble && pressed != null) {
        TrackMenuBubble(
            row = pressed,
            liked = false,
            onToggleLike = {},
            menu = menuFor,
            onMore = opening::more,
            onClosed = { opening.bubbleClosed(onClosed) }
        )
    }
    if (!opening.sheet) return
    WandaSheet(
        onDismissRequest = onClosed,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { dismiss ->
        TrackMenuSheetBody(menu = menuFor(dismiss), track = track, liked = false, onToggleLike = {})
    }
}

private fun shotCallbacks(inPlaylist: Boolean) = TrackActionCallbacks(
    onPlayNext = {},
    onAddToQueue = {},
    onShare = {},
    onAddToPlaylist = {},
    onStartRadio = {},
    onOpenArtist = {},
    onOpenAlbum = {},
    onRemove = {}.takeIf { inPlaylist },
    onDownload = {},
    onRemoveDownload = null,
    confirmsRemoveDownload = false,
    onResetProgress = null,
    onMoveUp = {}.takeIf { inPlaylist },
    onMoveDown = {}.takeIf { inPlaylist }
)

internal val GestureShotTracks = listOf(
    shotTrack("1", "Nightcall", "Kavinsky", "OutRun", 258_000),
    shotTrack("2", "Midnight City", "M83", "Hurry Up, We're Dreaming", 243_000),
    shotTrack("3", "Tadow", "Masego", "Lady Lady", 302_000),
    shotTrack("4", "Redbone", "Childish Gambino", "Awaken, My Love!", 326_000),
    shotTrack("5", "Breathe", "Télépopmusik", "Genetic World", 279_000),
    shotTrack("6", "Pink + White", "Frank Ocean", "Blonde", 184_000),
    shotTrack("7", "Instant Crush", "Daft Punk", "Random Access Memories", 337_000),
    shotTrack("8", "Myth", "Beach House", "Bloom", 258_000),
    shotTrack("9", "Sunset Lover", "Petit Biscuit", "Presence", 237_000)
)

private fun shotTrack(id: String, title: String, artist: String, album: String, durationMs: Long) = UnifiedTrack(
    id = "nav_$id",
    source = SourceType.NAVIDROME,
    title = title,
    artist = artist,
    album = album,
    albumId = "al_$id",
    artistId = "ar_$id",
    durationMs = durationMs,
    streamUri = "https://example.invalid/$id",
    artworkUrl = shotCover(id)
)
