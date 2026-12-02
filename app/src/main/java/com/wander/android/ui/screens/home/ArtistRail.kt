package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The artists this person listens to and follows, as a rail of cookie-shaped faces under Home's
 * greeting, and under it a card for the newest release among them that has not been opened yet.
 *
 * A followed artist with a release from the last fortnight wears a halo in the theme's colours. The
 * halo goes round once, the first time it is shown for that release, then stays still: it marks
 * news without an animation left running. Opening the artist, from the face or the card, takes the
 * colour away and folds the card. Faces that join late, when the server answers slowly, slide in.
 */
@Composable
internal fun ArtistRail(
    onOpenArtist: (String, String?) -> Unit,
    viewModel: ArtistRailViewModel = hiltViewModel()
) {
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    if (artists.isEmpty()) return
    val open = { artist: RailArtist ->
        viewModel.onOpened(artist)
        onOpenArtist(artist.name, artist.pageId)
    }
    Column {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            items(artists, key = { "rail-${it.key}" }) { artist ->
                RailFace(
                    artist = artist,
                    onTurned = { viewModel.onTurned(artist) },
                    onClick = { open(artist) },
                    modifier = Modifier.animateItem()
                )
            }
        }
        NewReleaseCard(artist = artists.filter { it.fresh }.maxByOrNull { it.release }, onOpen = open)
    }
}
