package com.wander.android.ui.screens.album

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.HeroConnectedSkeleton
import com.wander.android.ui.components.ImmersiveHeroSkeleton
import com.wander.android.ui.components.SkeletonRow

/**
 * The album page before its tracklist arrives.
 *
 * Six rows, which is short for an album — deliberately. The list grows downward as the real
 * tracklist lands, and growing reads as loading finishing; shrinking from a guessed twelve would
 * read as tracks being taken away.
 */
@Composable
internal fun AlbumSkeleton(contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    LazyColumn(
        contentPadding = contentPadding,
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header") { HeaderSkeleton() }
        items(6) {
            SkeletonRow(leadingSize = 44.dp, leadingShape = MaterialTheme.shapes.extraSmall)
        }
    }
}

/**
 * Matches [AlbumHero] box for box, so nothing shifts when the real header replaces it: play,
 * shuffle, share and download, what nearly every album and playlist shows.
 */
@Composable
private fun HeaderSkeleton() {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        ImmersiveHeroSkeleton(aspect = CoverAspect)
        HeroConnectedSkeleton(count = ALBUM_ACTION_COUNT)
    }
}

private const val ALBUM_ACTION_COUNT = 4
