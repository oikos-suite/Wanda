package com.wander.android.ui.screens.search.living

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.BackLayers
import com.wander.android.ui.components.CoverSpots
import com.wander.android.ui.components.LocalCoverSpots
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.selection.RowSwipeActions
import com.wander.android.ui.components.selection.TrackSwipeSteps
import com.wander.android.ui.screens.library.AlbumCard
import com.wander.android.ui.screens.search.SearchHeading
import com.wander.android.ui.theme.WanderTheme

/** A library of covers and what they become as [query] is typed; the field itself stands in. */
@Composable
internal fun LivingShotPage(query: () -> String, dark: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        val spots = remember { CoverSpots() }
        val typed = query()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BackLayers(
                page = if (typed.isEmpty()) null else Unit,
                onBack = {},
                base = { CompositionLocalProvider(LocalCoverSpots provides spots) { ShotLibrary() } }
            ) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 56.dp, bottom = 120.dp)) {
                    item {
                        LivingResults(
                            answer = remember(typed) { shotAnswer(typed) },
                            spots = spots,
                            calls = ShotCalls,
                            modifier = Modifier.fillMaxWidth(),
                            heading = { SearchHeading("Titres", link = "Voir les 14") }
                        )
                    }
                }
            }
            Box(contentAlignment = Alignment.BottomCenter) { StandInField(typed) }
        }
    }
}

internal val ShotCalls = LivingCalls(
    onOpen = {},
    onPlay = {},
    onMore = {},
    isSelected = { null },
    swipe = { track, isRow, modifier, content ->
        TrackSwipeSteps(
            track = track,
            liked = false,
            enabled = isRow,
            actions = RowSwipeActions(playNext = {}, queue = {}, like = { _, _ -> }, playlist = null),
            modifier = modifier
        ) { content() }
    }
)

@Composable
private fun ShotLibrary() {
    Column(Modifier.padding(top = 56.dp)) {
        Text(
            text = "Bibliothèque",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
        LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(horizontal = 8.dp)) {
            items(ShotAlbums, key = { it.id }) { album ->
                AlbumCard(album, index = 0, onClick = {}, artworkSize = 114.dp, sharedKey = albumArtKey(album.id))
            }
        }
    }
}

@Composable
private fun StandInField(typed: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(64.dp)
            .background(scheme.surfaceContainerHigh, CircleShape)
            .padding(horizontal = 20.dp)
    ) {
        Icon(Icons.Rounded.Search, null, tint = scheme.onSurfaceVariant)
        Text(
            text = typed.ifEmpty { "Rechercher" },
            style = MaterialTheme.typography.titleMedium,
            color = if (typed.isEmpty()) scheme.onSurfaceVariant else scheme.onSurface,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
