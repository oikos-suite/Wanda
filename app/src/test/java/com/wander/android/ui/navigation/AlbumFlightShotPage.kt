package com.wander.android.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.ui.components.CompactHeroTopBar
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.SharedArtworkLayout
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.collapsingTitleSource
import com.wander.android.ui.components.glassSource
import com.wander.android.ui.components.rememberCollapsingTitleState
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.screens.album.AlbumHero
import com.wander.android.ui.screens.album.HeroTitleMaxLines
import com.wander.android.ui.screens.library.AlbumCard
import com.wander.android.ui.theme.WanderTheme
import com.wander.android.ui.theme.heroTitle

/**
 * Two pages in the app's own navigation and page transitions ([detailDestination]): a grid of
 * albums under a title, and an album's page, its hero, sheet and collapsing bar as the real one
 * lays them out. The tapped cover flies into the hero ([com.wander.android.ui.components.sharedArtwork]),
 * on glass, as on a phone that blurs.
 */
@Composable
internal fun AlbumFlightShotPage() {
    WanderTheme(dynamicColor = false, darkTheme = false) {
        CompositionLocalProvider(LocalGlass provides rememberGlass(true)) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                val nav = rememberNavController()
                val motion = MaterialTheme.motionScheme
                SharedArtworkLayout(Modifier.fillMaxSize()) {
                    NavHost(navController = nav, startDestination = GRID) {
                        detailDestination(motion, GRID) {
                            androidx.compose.runtime.DisposableEffect(Unit) {
                                flightLog("grid on t=${android.os.SystemClock.uptimeMillis()}")
                                onDispose { flightLog("grid off t=${android.os.SystemClock.uptimeMillis()}") }
                            }
                            Column(Modifier.fillMaxSize().padding(top = TOP_INSET)) {
                                Text(
                                    "Bibliothèque",
                                    style = MaterialTheme.typography.headlineLarge,
                                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 16.dp)
                                )
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    itemsIndexed(ShotAlbums) { index, album ->
                                        AlbumCard(
                                            album = album,
                                            index = index,
                                            onClick = { nav.navigate("$ALBUM/$index") },
                                            sharedKey = albumArtKey(album.id),
                                            modifier = Modifier.then(
                                                if (index == 4) {
                                                    androidx.compose.ui.Modifier.onGloballyPositioned {
                                                        flightLog("card4 y=${it.positionInRoot().y} t=${android.os.SystemClock.uptimeMillis()}")
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        detailDestination(motion, "$ALBUM/{index}") { entry ->
                            val album = ShotAlbums[entry.arguments?.getString("index")?.toIntOrNull() ?: 0]
                            androidx.compose.runtime.DisposableEffect(Unit) {
                                flightLog("album on t=${android.os.SystemClock.uptimeMillis()}")
                                onDispose { flightLog("album off t=${android.os.SystemClock.uptimeMillis()}") }
                            }
                            ShotAlbumPage(album, onBack = nav::popBackStack)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShotAlbumPage(album: UnifiedAlbum, onBack: () -> Unit) {
    val list = rememberLazyListState()
    val title = rememberCollapsingTitleState(list)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize().glassSource(title.glass)) {
            item {
                AlbumHero(
                    title = album.title,
                    subtitle = "${album.artist} · 2024 · 9 titres",
                    artworkUrl = album.coverArtUrl,
                    onPlay = {},
                    onShuffle = {},
                    sharedKey = albumArtKey(album.id),
                    modifier = Modifier.padding(bottom = 16.dp),
                    titleModifier = Modifier.collapsingTitleSource(title)
                )
            }
            items(ShotTitles) { name ->
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp)
                )
            }
        }
        CompactHeroTopBar(
            titleState = title,
            onBack = onBack,
            title = album.title,
            onPlay = {},
            heroTitleStyle = MaterialTheme.typography.heroTitle,
            heroTitleMaxLines = HeroTitleMaxLines,
            topInset = TOP_INSET,
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

private val ShotAlbums = listOf(
    "Nuit blanche" to "Camille", "Horizons" to "Inès", "Rouge vif" to "Léo", "Marée" to "Manon",
    "Verdure" to "Yanis", "Soleil d’or" to "Camille"
).mapIndexed { i, (title, artist) ->
    val id = "${i + 1}"
    UnifiedAlbum(id = id, source = SourceType.NAVIDROME, title = title, artist = artist, coverArtUrl = shotCover(id))
}

private val ShotTitles = listOf(
    "Ouverture", "Lumière", "Sous la pluie", "Minuit", "Le départ", "Écho", "Retour", "Fin d’été", "Coda"
)

private val TOP_INSET = 48.dp
private const val GRID = "grid"
private const val ALBUM = "album"
