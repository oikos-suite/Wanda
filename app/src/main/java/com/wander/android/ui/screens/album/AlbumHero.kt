package com.wander.android.ui.screens.album

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.CARD_ARTWORK_CORNER
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.HeroArtwork
import com.wander.android.ui.components.HeroConnectedRow
import com.wander.android.ui.components.ImmersiveHero
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.sharedArtwork
import com.wander.android.ui.theme.pageTitle

/**
 * The top of an album or playlist page: the cover, at the size a cover is worth looking at, its
 * name, [meta] under it, and one loud button with three quiet ones.
 *
 * Playlists use this too. A playlist's cover is a cover, and giving the two pages different
 * headers would say they were different kinds of thing when the only real difference is who chose
 * the running order.
 */
@Composable
internal fun AlbumHero(
    title: String,
    artworkUrl: String?,
    actions: CollectionActions,
    modifier: Modifier = Modifier,
    /** On the title alone: how the page's collapsing bar tracks it. */
    titleModifier: Modifier = Modifier,
    /** Carries the cover in from the card that opened the page; see `sharedArtwork`. */
    sharedKey: String? = null,
    meta: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        ImmersiveHero(
            picture = { picture ->
                HeroArtwork(
                    url = artworkUrl,
                    contentDescription = title,
                    modifier = Modifier.sharedArtwork(sharedKey, HERO_ARTWORK_CORNER, CARD_ARTWORK_CORNER).then(picture)
                )
            }
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.pageTitle(title),
                maxLines = HERO_TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = titleModifier
            )
            meta()
        }
        HeroConnectedRow(
            actions = listOfNotNull(
                MenuAction(
                    Icons.Rounded.PlayArrow,
                    stringResource(R.string.action_play),
                    ActionEmphasis.PRIMARY,
                    onClick = actions.onPlay
                ),
                MenuAction(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), onClick = actions.onShuffle),
                actions.onDownload?.let {
                    MenuAction(Icons.Rounded.ArrowDownward, stringResource(actions.downloadLabel), onClick = it)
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

/** Shared with the page's collapsing bar, which must wrap the title exactly as the hero does. */
internal const val HERO_TITLE_MAX_LINES = 3
