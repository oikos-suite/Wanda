package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.ui.screens.library.AlbumCard
import com.wander.android.ui.theme.WanderTheme

/** What the page under the title holds. */
internal enum class MotionScene { LOADING, ALBUMS, EMPTY }

/**
 * A page that loads, lands and empties, built from the parts every page in the app shares: the
 * placeholders, the album cards whose covers come from the network, the empty state, a notice from
 * the top and the heart, at the end of the title's row.
 */
@Composable
internal fun MotionShotPage(scene: MotionScene, notices: SnackbarHostState) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box {
                Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
                    Title()
                    when (scene) {
                        MotionScene.LOADING -> Grid { items(LOADING_CARDS) { SkeletonCard() } }
                        MotionScene.ALBUMS -> Grid {
                            itemsIndexed(MotionAlbums, key = { _, album -> album.id }) { index, album ->
                                AlbumCard(album = album, index = index, onClick = {})
                            }
                        }
                        MotionScene.EMPTY -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                            EmptyState(
                                title = R.string.social_no_conversations_yet,
                                message = R.string.social_press_hold_any_track_send
                            )
                        }
                    }
                }
                WandaNoticeHost(notices, Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
            }
        }
    }
}

@Composable
private fun Title() {
    var liked by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
    ) {
        Text("Bibliothèque", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
        LikeButton(isLiked = liked, onToggle = { liked = !liked })
    }
}

@Composable
private fun Grid(content: LazyGridScope.() -> Unit) = LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    content = content
)

private val MotionAlbums = List(ALBUMS) { i ->
    UnifiedAlbum(
        id = "album-$i",
        source = SourceType.NAVIDROME,
        title = listOf("Nuit blanche", "Horizons", "Rouge vif", "Marée", "Verdure", "Soleil d’or")[i % 6],
        artist = listOf("Camille", "Inès", "Léo", "Manon", "Yanis")[i % 5],
        coverArtUrl = shotNetworkCover("${i % 9 + 1}")
    )
}

private const val ALBUMS = 18
private const val LOADING_CARDS = 6
