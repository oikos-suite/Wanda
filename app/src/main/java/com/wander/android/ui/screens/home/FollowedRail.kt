package com.wander.android.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.PersonShape

/**
 * The artists this account follows, as a rail of cookie-shaped faces under Home's greeting.
 *
 * An artist with a release from the last fortnight wears a halo in the theme's colours. The halo
 * goes round once, the first time it is shown for that release, then stays still: it marks news
 * without an animation left running. Opening the artist takes the colour away.
 */
@Composable
internal fun FollowedRail(
    onOpenArtist: (String, String?) -> Unit,
    viewModel: FollowedRailViewModel = hiltViewModel()
) {
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    if (artists.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.padding(top = 12.dp)
    ) {
        items(artists, key = { "rail-${it.artistId}" }) { artist ->
            RailFace(
                artist = artist,
                onTurned = { viewModel.onTurned(artist) },
                onClick = {
                    viewModel.onOpened(artist)
                    onOpenArtist(artist.name, artist.channelId)
                }
            )
        }
    }
}

@Composable
private fun RailFace(artist: RailArtist, onTurned: () -> Unit, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val halo = if (artist.fresh) {
        Brush.sweepGradient(listOf(colors.primary, colors.tertiary, colors.secondary, colors.primary))
    } else {
        Brush.linearGradient(listOf(colors.surfaceContainerHighest, colors.surfaceContainerHighest))
    }
    val rotation = remember(artist.artistId) { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(artist.artistId, artist.turn) {
        if (!artist.turn) return@LaunchedEffect
        rotation.animateTo(FULL_TURN, spec)
        onTurned()
    }
    val description = if (artist.fresh) {
        stringResource(R.string.home_rail_artist_new, artist.name)
    } else {
        artist.name
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(FACE_SIZE.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(FACE_SIZE.dp)) {
            Box(
                Modifier
                    .size(FACE_SIZE.dp)
                    .graphicsLayer { rotationZ = rotation.value }
                    .clip(PersonShape)
                    .background(halo)
            )
            Artwork(
                url = artist.portrait,
                contentDescription = null,
                sizeDp = (FACE_SIZE - HALO_WIDTH * 2).dp,
                shape = PersonShape
            )
        }
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (artist.fresh) FontWeight.Bold else FontWeight.Normal,
            color = if (artist.fresh) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

private const val FACE_SIZE = 64
private const val HALO_WIDTH = 4
private const val FULL_TURN = 360f
