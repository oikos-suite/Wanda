package com.wander.android.ui.screens.search.living

import com.wander.android.core.search.LibraryMatcher
import com.wander.android.core.search.SearchEntry
import com.wander.android.core.search.SearchField
import com.wander.android.core.search.SearchQuery
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.InstantSearch
import com.wander.android.ui.components.shotCover

private fun album(cover: Int, title: String, artist: String) = UnifiedAlbum(
    id = "$cover",
    source = SourceType.NAVIDROME,
    title = title,
    artist = artist,
    coverArtUrl = shotCover("$cover")
)

/** A made-up library, on the film tracks' covers. */
internal val ShotAlbums = listOf(
    album(1, "Constellation", "Camille"),
    album(2, "Le grand large", "Léo"),
    album(3, "Contretemps", "Manon"),
    album(4, "Marée haute", "Yanis"),
    album(5, "Soleil d’hiver", "Inès"),
    album(6, "Quatre saisons", "Camille"),
    album(7, "Sous la pluie", "Léo"),
    album(8, "Océan", "Manon"),
    album(9, "Feu de joie", "Yanis")
)

private val ShotSongs = listOf(
    1 to "Premiers pas", 1 to "Étoile du soir", 2 to "Cerisiers", 2 to "Changer d’air", 3 to "Contre-jour",
    3 to "Escapade", 4 to "Coquillages", 5 to "Solstice", 6 to "Octobre", 7 to "Orages", 8 to "Outre-mer",
    9 to "Braises"
).mapIndexed { index, (cover, title) ->
    val album = ShotAlbums[cover - 1]
    UnifiedTrack(
        id = "song$index",
        source = SourceType.NAVIDROME,
        title = title,
        artist = album.artist,
        album = album.title,
        albumId = album.id,
        artworkUrl = album.coverArtUrl
    )
}

/** What the app's own matching answers to [query] over it. */
internal fun shotAnswer(query: String): InstantAnswer {
    val albums = ShotAlbums.map { entry(it.id, it.title, it.artist) }
    val songs = ShotSongs.map { entry(it.id, it.title, it.artist) }
    val parsed = SearchQuery(query)
    val records = LibraryMatcher.search(albums, parsed, LIMIT).map { id ->
        InstantMatch.Record(ShotAlbums.first { it.id == id })
    }
    val tracks = LibraryMatcher.search(songs, parsed, LIMIT).map { id ->
        InstantMatch.Song(ShotSongs.first { it.id == id })
    }
    val artist = LibraryMatcher.search(ShotAlbums.map { entry(it.artist, it.artist, "") }, parsed, 1).firstOrNull()
        ?.let { name -> InstantMatch.Artist(name, artistId = null, songs = ShotSongs.count { it.artist == name }) }
    return InstantSearch.pick(query, artist, records, tracks)
}

private fun entry(id: String, title: String, artist: String) = SearchEntry(
    id = id,
    rank = 0,
    fields = listOf(
        SearchField(title, LibraryMatcher.NAME_WEIGHT),
        SearchField(artist, LibraryMatcher.CREDIT_WEIGHT)
    )
)

private const val LIMIT = 12
