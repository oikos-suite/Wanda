package com.wander.android.ui.screens.artist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ArtistMonogram
import com.wander.android.ui.components.FACE_ARTWORK_CORNER
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.HeroArtwork
import com.wander.android.ui.components.HeroConnectedRow
import com.wander.android.ui.components.HeroMeta
import com.wander.android.ui.components.ImmersiveHero
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.artistFaceKey
import com.wander.android.ui.components.sharedArtwork
import com.wander.android.ui.theme.pageTitle

/**
 * The top of an artist page: their portrait edge to edge, their name under it, and the things you
 * can do with them. It opens like every detail page; see [ImmersiveHero].
 *
 * The portrait is the backend's when it publishes one, and a monogram when it does not. It is
 * deliberately never a cover off one of their records: that fallback is how a correct biography
 * ended up beside a stranger's photograph. Wanda has no artist photography and does not guess.
 */
@Composable
internal fun ArtistHero(
    name: String,
    facts: String,
    imageUrl: String?,
    actions: ArtistActions,
    modifier: Modifier = Modifier,
    /** On the name alone: how the page's collapsing bar tracks it. */
    titleModifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        ImmersiveHero(
            picture = { picture ->
                if (imageUrl.isNullOrBlank()) {
                    ArtistMonogram(name = name, modifier = picture)
                } else {
                    HeroArtwork(
                        url = imageUrl,
                        contentDescription = name,
                        modifier = Modifier
                            .sharedArtwork(artistFaceKey(name), HERO_ARTWORK_CORNER, FACE_ARTWORK_CORNER)
                            .then(picture)
                    )
                }
            }
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.pageTitle(name),
                maxLines = ARTIST_NAME_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = titleModifier
            )
            if (facts.isNotEmpty()) HeroMeta(facts)
        }
        HeroConnectedRow(
            actions = listOfNotNull(
                MenuAction(
                    Icons.Rounded.PlayArrow,
                    stringResource(R.string.action_play),
                    ActionEmphasis.PRIMARY,
                    onClick = actions.onPlay
                ),
                MenuAction(
                    Icons.Rounded.Podcasts,
                    stringResource(R.string.artist_start_radio),
                    onClick = actions.onRadio
                ),
                actions.isFollowing?.let { following ->
                    MenuAction(
                        icon = if (following) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAddAlt1,
                        label = stringResource(
                            if (following) R.string.artist_stop_following else R.string.artist_follow_for_new_releases,
                            name
                        ),
                        selected = following,
                        onClick = actions.onToggleFollow
                    )
                },
                MenuAction(
                    Icons.Rounded.MoreHoriz,
                    stringResource(R.string.common_more_options),
                    onClick = actions.onMore
                )
            )
        )
    }
}

/** Shared with the page's collapsing bar, which must wrap the name exactly as the hero does. */
internal const val ARTIST_NAME_MAX_LINES = 2
