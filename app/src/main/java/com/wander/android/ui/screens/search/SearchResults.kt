package com.wander.android.ui.screens.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.ui.components.CoverSpots
import com.wander.android.ui.components.selection.TrackSelectionState
import com.wander.android.ui.screens.search.living.LivingResults

/** The library's own answers as they are typed, then everything the full search found besides them. */
@Composable
internal fun SearchResults(
    state: SearchUiState,
    instant: InstantAnswer,
    query: String,
    spots: CoverSpots,
    selection: TrackSelectionState,
    calls: SearchResultCalls,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var isLyricsExpanded by rememberSaveable(query) { mutableStateOf(false) }
    var arePlaylistsExpanded by rememberSaveable(query) { mutableStateOf(false) }
    val living = livingCalls(selection, calls)
    val rest = remember(state, instant) { state.without(instant.matches) }
    LazyColumn(contentPadding = contentPadding, modifier = modifier.fillMaxSize()) {
        // Always there, so that its last answers can shrink away when nothing matches any more.
        item(key = "living", contentType = "living") {
            LivingResults(instant, spots, living, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }
        if (state.isSearching) {
            item(key = "searching", contentType = "searching") {
                Box(Modifier.fillMaxWidth().padding(24.dp).animateItem(), Alignment.Center) { LoadingIndicator() }
            }
        }
        artistResultsSection(rest.artists, calls.onOpenArtist)
        albumResultsSection(rest.albums, onLongPressAlbum = calls.onAlbumMenu, onOpenAlbum = calls.onOpenAlbum)
        playlistResultsSection(
            playlists = rest.playlists,
            expanded = arePlaylistsExpanded,
            onToggleExpanded = { arePlaylistsExpanded = !arePlaylistsExpanded },
            onOpenPlaylist = calls.onOpenPlaylist
        )
        lyricMatchesSection(
            matches = rest.lyricMatches,
            query = query,
            expanded = isLyricsExpanded,
            onToggleExpanded = { isLyricsExpanded = !isLyricsExpanded },
            onPlay = { match -> calls.onPlayFrom(match.track, match.timestampMs) },
            onLongPress = calls.onTrackMenu
        )
        trackResultsSection(
            tracks = rest.results,
            withHeader = instant.matches.isNotEmpty() || rest.lyricMatches.isNotEmpty() || rest.albums.isNotEmpty() ||
                rest.artists.isNotEmpty() || rest.playlists.isNotEmpty(),
            selection = selection,
            onPlay = calls.onPlay,
            onLongPress = calls.onTrackMenu
        )
    }
}

/** What is already on show above needs no second place below. */
private fun SearchUiState.without(shown: List<InstantMatch>): SearchUiState {
    val keys = shown.mapTo(HashSet(), InstantMatch::key)
    return copy(
        results = results.filterNot { InstantMatch.Song(it).key in keys },
        albums = albums.filterNot { InstantMatch.Record(it).key in keys }
    )
}
