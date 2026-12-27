package com.wander.android.ui.screens.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.CoverSpots
import com.wander.android.ui.components.flatListItem
import com.wander.android.ui.components.selection.TrackSelectionState
import com.wander.android.ui.screens.library.AlbumRow
import com.wander.android.ui.screens.search.living.LivingResults

/** What a search found, all of it or the part [focus] is on. */
@Composable
internal fun SearchResults(
    focus: SearchFocus,
    found: SearchFound,
    query: String,
    spots: CoverSpots,
    selection: TrackSelectionState,
    calls: SearchResultCalls,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var isLyricsExpanded by rememberSaveable(query) { mutableStateOf(false) }
    val living = livingCalls(selection, calls)
    // One list for each: a part opened from its heading starts at its top, and going back to all of
    // them lands where they were left.
    val states = rememberSaveableStateHolder()
    states.SaveableStateProvider(focus) {
        LazyColumn(contentPadding = contentPadding, modifier = modifier.fillMaxSize()) {
            when (focus) {
                SearchFocus.ALL -> {
                    // Always there, so that its last answers can shrink away when nothing matches any more.
                    item(key = "living", contentType = "living") {
                        LivingResults(found.instant, spots, living, Modifier.fillMaxWidth()) {
                            SongsHeading(found, calls)
                        }
                    }
                    everything(found, query, selection, calls, isLyricsExpanded) {
                        isLyricsExpanded = !isLyricsExpanded
                    }
                }
                SearchFocus.ALBUMS -> itemsIndexed(found.albums, key = { _, album -> album.id }) { index, album ->
                    AlbumRow(
                        album, index,
                        onClick = { calls.onOpenAlbum(album.id) },
                        onMore = { calls.onAlbumMenu(album) },
                        modifier = Modifier.animateItem().flatListItem()
                    )
                }
                SearchFocus.ARTISTS -> artistRows(found.artists, calls.onOpenArtist)
                SearchFocus.PLAYLISTS -> playlistRows(found.playlists, calls.onOpenPlaylist)
                SearchFocus.SONGS, SearchFocus.VIDEOS, SearchFocus.PODCASTS -> trackRows(found.songs, selection, calls)
            }
            if (found.isSearching) {
                item(key = "searching", contentType = "searching") {
                    Box(Modifier.fillMaxWidth().padding(24.dp).animateItem(), Alignment.Center) { LoadingIndicator() }
                }
            }
        }
    }
}

/** What follows the library's own answers: the first few of each part, whose headings open the rest. */
private fun LazyListScope.everything(
    found: SearchFound,
    query: String,
    selection: TrackSelectionState,
    calls: SearchResultCalls,
    isLyricsExpanded: Boolean,
    onToggleLyrics: () -> Unit
) {
    if (found.moreSongs.isNotEmpty() && found.instant.matches.size < 2) {
        item(key = "header_tracks", contentType = "section_header") {
            SongsHeading(found, calls, Modifier.padding(top = 12.dp).animateItem())
        }
    }
    trackRows(found.moreSongs, selection, calls)
    albumResultsSection(found.moreAlbums, calls)
    artistResultsSection(found.artists, calls.onOpenArtist)
    if (found.playlists.isNotEmpty()) {
        searchSectionHeader(
            key = "header_playlists",
            title = R.string.search_section_playlists,
            count = found.playlists.size,
            shown = PLAYLISTS_SHOWN,
            onAll = { calls.onFocus(SearchFocus.PLAYLISTS) }
        )
        playlistRows(found.playlists.take(PLAYLISTS_SHOWN), calls.onOpenPlaylist)
    }
    lyricMatchesSection(
        matches = found.lyricMatches,
        query = query,
        expanded = isLyricsExpanded,
        onToggleExpanded = onToggleLyrics,
        onPlay = { match -> calls.onPlayFrom(match.track, match.timestampMs) },
        onLongPress = calls.onTrackMenu
    )
}

@Composable
private fun SongsHeading(found: SearchFound, calls: SearchResultCalls, modifier: Modifier = Modifier) {
    SearchHeading(
        title = stringResource(R.string.search_songs),
        link = if (found.hasMoreSongs) stringResource(R.string.search_all_count, found.songs.size) else null,
        onLink = { calls.onFocus(SearchFocus.SONGS) },
        modifier = modifier
    )
}

private const val PLAYLISTS_SHOWN = 3
