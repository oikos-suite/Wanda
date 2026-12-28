package com.wander.android.ui.screens.search

import androidx.compose.runtime.Immutable
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.LyricMatch
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedArtist
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack

/** What a search has found so far: the library's own [instant] answers and the full search's, as one. */
@Immutable
internal class SearchFound(val instant: InstantAnswer, state: SearchUiState) {
    private val shownSongs = instant.matches.filterIsInstance<InstantMatch.Song>().map { it.track }
    private val best = instant.matches.firstOrNull()

    val isSearching: Boolean = state.isSearching
    val lyricMatches: List<LyricMatch> = state.lyricMatches
    val playlists: List<UnifiedPlaylist> = state.playlists

    /** Everything of each kind, the library's first. */
    val songs: List<UnifiedTrack> = (shownSongs + state.results).distinctBy { it.id }
    val albums: List<UnifiedAlbum> =
        (listOfNotNull((best as? InstantMatch.Record)?.album) + instant.records + state.albums).distinctBy { it.id }
    val artists: List<UnifiedArtist> = state.artists

    /** The first songs besides those the library answered with, and the albums besides the best answer. */
    val moreSongs: List<UnifiedTrack> =
        (songs - shownSongs.toSet()).take((SONGS_SHOWN - shownSongs.size).coerceAtLeast(0))
    val moreAlbums: List<UnifiedAlbum> = albums.filterNot { InstantMatch.Record(it).key == best?.key }

    val hasMoreSongs: Boolean = songs.size > shownSongs.size + moreSongs.size

    fun isEmptyIn(focus: SearchFocus): Boolean = when (focus) {
        SearchFocus.ALL -> best == null && songs.isEmpty() && albums.isEmpty() && artists.isEmpty() &&
            playlists.isEmpty() && lyricMatches.isEmpty()
        SearchFocus.ALBUMS -> albums.isEmpty()
        SearchFocus.ARTISTS -> artists.isEmpty()
        SearchFocus.PLAYLISTS -> playlists.isEmpty()
        SearchFocus.SONGS, SearchFocus.VIDEOS, SearchFocus.PODCASTS -> songs.isEmpty()
    }

    private companion object {
        const val SONGS_SHOWN = 5
    }
}
