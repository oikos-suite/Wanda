package com.wander.android.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack

/**
 * The top of the track menu: cover, title, the ways to the artist and the album as chips, and the
 * heart on the right. Those three used to be a button each in the grid below; up here they read as
 * part of the track they belong to, and the grid is left with what you *do* to it.
 */
@Composable
internal fun TrackMenuHeader(
    track: UnifiedTrack,
    links: List<TrackMenuLink>,
    liked: Boolean,
    /** Null when the track's source keeps no favourites; the heart is then absent. */
    onToggleLike: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 16.dp, top = 2.dp, bottom = 4.dp)
    ) {
        Artwork(
            url = track.artworkUrl,
            contentDescription = null,
            sizeDp = CoverSize,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(CoverSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.scrollingTitle()
            )
            TrackMenuLinks(track, links)
        }
        if (onToggleLike != null) {
            TrackMenuLike(liked = liked, onToggle = onToggleLike, modifier = Modifier.size(LikeSize))
        }
    }
}

@Composable
private fun TrackMenuLinks(track: UnifiedTrack, links: List<TrackMenuLink>) {
    // With no artist chip (offline, or opened from somewhere with nowhere to go) the name is still
    // worth reading, so it stays as plain text ahead of the album.
    val plainArtist = track.artist.takeIf { it.isNotBlank() && links.none { link -> !link.album } }
    val scroll = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .fadeTrailingEdge(scroll)
            .horizontalScroll(scroll)
    ) {
        plainArtist?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        links.forEach { LinkChip(track, it) }
    }
}

@Composable
private fun LinkChip(track: UnifiedTrack, link: TrackMenuLink) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = LINK_PRESSED_SCALE, label = "linkPress")
    Surface(
        onClick = link.onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        interactionSource = interaction,
        modifier = Modifier
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 3.dp, end = 12.dp, top = 3.dp, bottom = 3.dp)
        ) {
            if (link.album) {
                Artwork(
                    url = track.artworkUrl,
                    contentDescription = null,
                    sizeDp = LinkAvatarSize,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.size(LinkAvatarSize)
                )
            } else {
                ArtistFace()
            }
            Text(text = link.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun ArtistFace() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(LinkAvatarSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Fades the chips out at the trailing edge while more of them lie past it, so a long credit reads
 * as "scroll for more" rather than as cut off. Drawn as a mask, like the lyrics' edges, so it works
 * over whatever the sheet's surface is.
 */
private fun Modifier.fadeTrailingEdge(scroll: ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.value >= scroll.maxValue) return@drawWithContent
        val fade = size.width * TRAILING_FADE
        val (startX, endX) = if (layoutDirection == LayoutDirection.Ltr) {
            size.width - fade to size.width
        } else {
            fade to 0f
        }
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = startX, endX = endX),
            blendMode = BlendMode.DstIn
        )
    }

private val CoverSize = 52.dp
private val LinkAvatarSize = 22.dp

/** How much of the chip row's width the trailing fade takes. */
private const val TRAILING_FADE = 0.15f
private const val LINK_PRESSED_SCALE = 0.9f
