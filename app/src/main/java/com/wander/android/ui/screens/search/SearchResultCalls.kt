package com.wander.android.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.selection.SelectedTrack
import com.wander.android.ui.components.selection.TrackSelectionState
import com.wander.android.ui.components.selection.TrackSwipeBox
import com.wander.android.ui.screens.search.living.LivingCalls

/** What a result does. */
internal class SearchResultCalls(
    val onOpenAlbum: (String) -> Unit,
    val onOpenArtist: (String, String?) -> Unit,
    val onOpenPlaylist: (String) -> Unit,
    val onPlay: (UnifiedTrack) -> Unit,
    val onPlayFrom: (UnifiedTrack, Long?) -> Unit,
    val onTrackMenu: (UnifiedTrack) -> Unit,
    val onAlbumMenu: (UnifiedAlbum) -> Unit,
    val onFocus: (SearchFocus) -> Unit
)

/** The same, for the library's own answers, which are of every kind. */
@Composable
internal fun livingCalls(
    selection: TrackSelectionState,
    calls: SearchResultCalls,
    albums: SearchAlbumActionsViewModel = hiltViewModel()
): LivingCalls = LivingCalls(
    onOpen = { match ->
        when (match) {
            is InstantMatch.Artist -> calls.onOpenArtist(match.name, match.artistId)
            is InstantMatch.Record -> calls.onOpenAlbum(match.album.id)
            is InstantMatch.Song -> selection.onTap(match.selected()) { calls.onPlay(match.track) }()
        }
    },
    onPlay = { match ->
        when (match) {
            is InstantMatch.Artist -> albums.play(match)
            is InstantMatch.Record -> albums.play(match.album)
            is InstantMatch.Song -> calls.onPlay(match.track)
        }
    },
    onMore = { match ->
        when (match) {
            is InstantMatch.Artist -> Unit
            is InstantMatch.Record -> calls.onAlbumMenu(match.album)
            is InstantMatch.Song -> selection.onLongPress(match.selected()) { calls.onTrackMenu(match.track) }?.invoke()
        }
    },
    isSelected = { match -> (match as? InstantMatch.Song)?.let { selection.stateOf(it.track.id) } },
    swipe = { track, isRow, modifier, content ->
        TrackSwipeBox(track, enabled = isRow && !selection.isActive, modifier = modifier) { content() }
    }
)

private fun InstantMatch.Song.selected() = SelectedTrack(track.id, track)
