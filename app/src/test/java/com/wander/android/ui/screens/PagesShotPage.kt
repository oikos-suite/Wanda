package com.wander.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.ui.components.CoverSpots
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.components.HeroMeta
import com.wander.android.ui.components.NumberedTrackRow
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.flatListItem
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.screens.album.AlbumHero
import com.wander.android.ui.screens.album.CollectionActions
import com.wander.android.ui.screens.artist.ArtistActions
import com.wander.android.ui.screens.artist.ArtistHero
import com.wander.android.ui.screens.artist.ArtistSectionTitle
import com.wander.android.ui.screens.home.HomeButtons
import com.wander.android.ui.screens.home.HomeHero
import com.wander.android.ui.screens.home.HomeHeroActions
import com.wander.android.ui.screens.home.HomeLead
import com.wander.android.ui.screens.home.HomeTopActions
import com.wander.android.ui.screens.home.QuickPicksHeader
import com.wander.android.ui.screens.home.TrackPagerShelf
import com.wander.android.ui.screens.library.AlbumCard
import com.wander.android.ui.screens.library.AlbumGrid
import com.wander.android.ui.screens.library.LibraryChipActions
import com.wander.android.ui.screens.library.LibraryFilterRow
import com.wander.android.ui.screens.library.LibraryFilterRowState
import com.wander.android.ui.screens.library.LibrarySectionChips
import com.wander.android.ui.screens.library.LibraryTab
import com.wander.android.ui.screens.library.LibraryTitleRow
import com.wander.android.ui.screens.search.SearchFilterRow
import com.wander.android.ui.screens.search.SearchFocus
import com.wander.android.ui.screens.search.SearchHeading
import com.wander.android.ui.screens.search.living.LivingResults
import com.wander.android.ui.screens.search.living.ShotCalls
import com.wander.android.ui.theme.CoverPageTheme
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.WanderTheme

/** The app's main pages as they open, over the film's covers and without the view models behind them. */
@Composable
internal fun PagesShotPage(dark: Boolean, page: @Composable () -> Unit) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        CoverTintedTheme(seedColor = null, base = MaterialTheme.colorScheme, dark = dark, amoled = false) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { page() }
        }
    }
}

@Composable
internal fun ShotHome() {
    val album = ShotRecords[0]
    CoverPageTheme(album.coverArtUrl) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Box {
                    HomeHero(
                        HomeLead(
                            GestureShotTracks[0].copy(album = album.title, artist = album.artist, albumId = album.id),
                            isInPlayer = true,
                            leftMs = 94_000L
                        ),
                        HomeHeroActions({}, {}, {})
                    )
                    HomeButtons(
                        HomeTopActions(emptyList(), null, {}, {}, null, {}),
                        Modifier.align(Alignment.TopEnd).padding(top = 40.dp, end = 16.dp)
                    )
                }
            }
            item {
                Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(12.dp)) {
                    QuickPicksHeader("À écouter", onPlay = {})
                    TrackPagerShelf(GestureShotTracks, rememberPagerState { 2 }, onPlay = {}, onLongPress = {})
                }
            }
        }
    }
}

@Composable
internal fun ShotLibrary() {
    val filters = LibraryFilterRowState(
        tab = LibraryTab.ALBUMS,
        offered = emptyList(),
        on = emptySet(),
        sources = listOf(SourceType.NAVIDROME, SourceType.LOCAL),
        source = null,
        sort = LibrarySort.DATE_ADDED
    )
    Column(Modifier.padding(top = 32.dp)) {
        LibraryTitleRow(onOpenHistory = {}) { IconButton({}) { Icon(Icons.Rounded.MoreVert, null) } }
        LibrarySectionChips(LibraryTab.Default, LibraryTab.ALBUMS, onSelect = {})
        LibraryFilterRow(filters, LibraryChipActions({ _, _ -> }, {}, { _, _ -> }, onNewPlaylist = null))
        AlbumGrid(ShotRecords, PaddingValues(bottom = 150.dp), onOpenAlbum = {})
    }
}

@Composable
internal fun ShotRecord() = ShotCollection(ShotRecords[1]) { record ->
    HeroMeta("2024, 9 titres, 41 min", by = record.artist)
}

@Composable
internal fun ShotPlaylist() = ShotCollection(ShotRecords[5].copy(title = "Dimanche matin")) {
    HeroMeta("Subsonic, 24 titres")
}

@Composable
private fun ShotCollection(record: UnifiedAlbum, meta: @Composable (UnifiedAlbum) -> Unit) {
    CoverPageTheme(record.coverArtUrl) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                AlbumHero(
                    title = record.title,
                    artworkUrl = record.coverArtUrl,
                    actions = CollectionActions({}, {}, onDownload = {}, R.string.album_download_all, {})
                ) { meta(record) }
            }
            itemsIndexed(GestureShotTracks) { index, track ->
                if (record.title == ShotRecords[1].title) {
                    NumberedTrackRow(track, index + 1, onPlay = {}, onLongPress = {})
                } else {
                    TrackRow(track, onPlay = {}, onLongPress = {}, onMore = {}, modifier = Modifier.flatListItem())
                }
            }
        }
    }
}

@Composable
internal fun ShotArtist() {
    val face = ShotRecords[4].coverArtUrl
    CoverPageTheme(face) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                ArtistHero(
                    name = "Camille",
                    facts = "214 titres, 12 albums",
                    imageUrl = face,
                    actions = ArtistActions({}, {}, isFollowing = false, {}, {})
                )
            }
            item { ArtistSectionTitle("Titres populaires", action = "Tout voir") }
            itemsIndexed(GestureShotTracks.take(5)) { index, track ->
                NumberedTrackRow(track, index + 1, onPlay = {}, onLongPress = {})
            }
        }
    }
}

@Composable
internal fun ShotSearch() {
    val answer = InstantAnswer(
        query = "cam",
        matches = listOf(InstantMatch.Artist("Camille", null, songs = 12)) +
            GestureShotTracks.take(3).map { InstantMatch.Song(it.copy(artist = "Camille")) }
    )
    Column(Modifier.padding(top = 32.dp)) {
        val sources = listOf(SourceType.NAVIDROME, SourceType.LOCAL)
        SearchFilterRow(SearchFocus.ALL, {}, sources, sources.toSet(), {}, {})
        LivingResults(answer, CoverSpots(), ShotCalls, Modifier.fillMaxWidth()) {
            SearchHeading("Titres", link = "Voir les 14")
        }
        SearchHeading("Albums", Modifier.padding(top = 12.dp))
        Row(Modifier.padding(start = 14.dp)) {
            ShotRecords.take(3).forEachIndexed { index, record ->
                AlbumCard(record, index, onClick = {}, artworkSize = 132.dp, modifier = Modifier.width(144.dp))
            }
        }
    }
}

private val ShotRecords = listOf(
    "Constellation" to "Camille",
    "Le grand large" to "Léo",
    "Contretemps" to "Manon",
    "Marée haute" to "Yanis",
    "Soleil d’hiver" to "Inès",
    "Quatre saisons" to "Camille",
    "Sous la pluie" to "Léo",
    "Océan" to "Manon"
).mapIndexed { index, (title, artist) ->
    UnifiedAlbum(
        id = "$index",
        source = SourceType.NAVIDROME,
        title = title,
        artist = artist,
        coverArtUrl = shotCover("${index + 1}")
    )
}
