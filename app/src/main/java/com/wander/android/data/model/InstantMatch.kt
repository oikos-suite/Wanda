package com.wander.android.data.model

import androidx.compose.runtime.Immutable

/** One of the library's own answers to a search, shown while it is still being typed. */
@Immutable
sealed interface InstantMatch {
    /** Unique among answers of both kinds. */
    val key: String
    val title: String
    val artist: String
    val coverUrl: String?

    /** The record this is, or that it is on. */
    val albumId: String?

    /** Someone whose [songs] songs are in the library; [songs] is never 0. */
    data class Artist(val name: String, val artistId: String?, val songs: Int) : InstantMatch {
        override val key get() = "artist_$name"
        override val title get() = name
        override val artist get() = name
        override val coverUrl get() = null
        override val albumId get() = null
    }

    data class Record(val album: UnifiedAlbum) : InstantMatch {
        override val key get() = "record_${album.id}"
        override val title get() = album.title
        override val artist get() = album.artist
        override val coverUrl get() = album.coverArtUrl
        override val albumId get() = album.id
    }

    data class Song(val track: UnifiedTrack) : InstantMatch {
        override val key get() = "song_${track.id}"
        override val title get() = track.title
        override val artist get() = track.artist
        override val coverUrl get() = track.artworkUrl
        override val albumId get() = track.albumId
    }
}

/**
 * The library's answers to [query], which is what the letters they light up are matched against:
 * the best of any kind first in [matches], then songs. [records] are the albums besides that one.
 */
@Immutable
data class InstantAnswer(
    val query: String = "",
    val matches: List<InstantMatch> = emptyList(),
    val records: List<UnifiedAlbum> = emptyList()
)
