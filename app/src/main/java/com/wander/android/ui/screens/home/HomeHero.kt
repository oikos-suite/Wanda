package com.wander.android.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.HeroArtwork
import com.wander.android.ui.components.HeroMeta
import com.wander.android.ui.components.ImmersiveHero
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.sharedArtwork
import com.wander.android.ui.theme.pageTitle

/** Home opens on the music itself: the last album's cover, where it was left, and one tap to go on. */
@Composable
internal fun HomeHero(lead: HomeLead, actions: HomeHeroActions, modifier: Modifier = Modifier) {
    val track = lead.track
    val album = track.album?.takeIf { it.isNotBlank() }
    val title = album ?: track.title
    val open = track.albumId?.let { id -> Modifier.clickable { actions.onOpenAlbum(id) } } ?: Modifier
    Column(modifier.fillMaxWidth()) {
        ImmersiveHero(
            modifier = open,
            picture = { picture ->
                HeroArtwork(
                    url = track.artworkUrl,
                    contentDescription = title,
                    modifier = Modifier
                        .sharedArtwork(track.albumId?.let(::albumArtKey), HERO_ARTWORK_CORNER, HERO_ARTWORK_CORNER)
                        .then(picture)
                )
            }
        ) {
            Text(
                text = stringResource(if (lead.isPlaying) R.string.home_lead_playing else R.string.home_lead_resume),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.pageTitle(title),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            HeroMeta(
                listOfNotNull(
                    track.title.takeIf { album != null },
                    lead.leftMs?.let { stringResource(R.string.home_lead_left, clock(it)) } ?: track.artist
                ).joinToString()
            )
        }
        HomeHeroButtons(lead.isPlaying, actions)
    }
}

@Composable
private fun HomeHeroButtons(isPlaying: Boolean, actions: HomeHeroActions) {
    ConnectedGroup(
        actions = listOf(
            MenuAction(
                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (isPlaying) R.string.action_pause else R.string.session_resume),
                ActionEmphasis.PRIMARY,
                onClick = actions.onResume
            ),
            MenuAction(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), onClick = actions.onShuffle)
        ),
        size = ConnectedSize.HERO,
        weights = listOf(RESUME_WEIGHT, 1f),
        text = { if (it.emphasis == ActionEmphasis.PRIMARY) it.label else "" },
        modifier = Modifier.padding(start = PageInset, top = 18.dp).width(ButtonsWidth)
    )
}

/** "2:06". */
private fun clock(ms: Long): String {
    val seconds = ms / MS_PER_SECOND
    return "%d:%02d".format(seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)
}

private const val MS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L
private const val RESUME_WEIGHT = 2.9f
private val ButtonsWidth = 248.dp
