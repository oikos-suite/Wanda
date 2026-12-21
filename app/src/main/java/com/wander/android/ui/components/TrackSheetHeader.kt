package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * Common track header used at the top of bottom action sheets ([TrackActionsSheet] and
 * [com.wander.android.ui.screens.player.NowPlayingMenuDrawer]): the cover, the title over "artist ·
 * album" and, when the track can be liked, the heart, so liking is one tap from the top.
 */
@Composable
internal fun TrackSheetHeader(
    track: UnifiedTrack,
    modifier: Modifier = Modifier,
    like: SheetLike? = null
) {
    SheetHeader(
        artworkUrl = track.artworkUrl,
        title = track.title,
        subtitle = listOfNotNull(track.artist, track.album?.takeIf { it.isNotBlank() }).joinToString(" · "),
        modifier = modifier,
        like = like
    )
}

/** The top of every menu sheet: a cover, a title over a [subtitle], and the heart when [like] is given. */
@Composable
internal fun SheetHeader(
    artworkUrl: String?,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    like: SheetLike? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 14.dp)
    ) {
        Artwork(
            url = artworkUrl,
            contentDescription = null,
            sizeDp = CoverSize,
            shape = MaterialTheme.shapes.medium,
            // Where a queued track's cover leaves from on its way to the mini player.
            modifier = Modifier.reportsScreenBounds { QueueAnswer.menuCover = it }.size(CoverSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp),
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.scrollingTitle()
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.scrollingTitle()
            )
        }
        like?.let { SheetLikeButton(it) }
    }
}

/**
 * A round heart: a neutral surface while off, filled with the primary container once liked. The
 * player's title block wears it too, on [offContainer] one step up from its panel.
 */
@Composable
internal fun SheetLikeButton(
    like: SheetLike,
    modifier: Modifier = Modifier,
    offContainer: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        if (pressed) PressedCorner else LikeSize / 2,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "likeCorner"
    )
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(
        if (like.liked) scheme.primaryContainer else offContainer,
        effects,
        label = "likeContainer"
    )
    val content by animateColorAsState(
        if (like.liked) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        effects,
        label = "likeContent"
    )
    Surface(
        onClick = like.onToggle,
        interactionSource = interaction,
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        modifier = modifier
            .size(LikeSize)
            .instantPress(interaction)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (like.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                // Says what a tap does, which also tells whether it is liked now.
                contentDescription = stringResource(if (like.liked) R.string.action_unlike else R.string.action_like),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private val CoverSize = 56.dp
private val LikeSize = 48.dp
private val PressedCorner = 14.dp
