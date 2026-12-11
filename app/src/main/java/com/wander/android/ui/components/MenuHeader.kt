package com.wander.android.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.sp
import com.wander.android.data.model.UnifiedTrack

/**
 * The top of a long-press menu, as the mockup draws it: the cover, the title over one plain [line]
 * — an artist and an album, an album's year — and the heart on the right; under them, the ways to
 * the artist and the album as chips of their own.
 *
 * In a [LivingSheet] the cover is not drawn here: the header keeps an empty slot of its size, and
 * the sheet flies the cover into it. Anywhere else (the player's menu) the cover is drawn in place.
 */
@Composable
internal fun MenuHeader(
    artworkUrl: String?,
    title: String,
    line: String?,
    links: List<TrackMenuLink>,
    modifier: Modifier = Modifier,
    liked: Boolean = false,
    /** Null where nothing can be liked; the heart is then absent. */
    onToggleLike: (() -> Unit)? = null
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MenuSectionGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val slot = LocalCoverSlot.current
            if (slot != null) {
                Spacer(Modifier.size(CoverSlotSize).coverSlot(slot))
            } else {
                Artwork(
                    url = artworkUrl,
                    contentDescription = null,
                    sizeDp = CoverSlotSize,
                    shape = MaterialShapes.Square.toShape(),
                    modifier = Modifier.size(CoverSlotSize)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = TitleWeight),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.scrollingTitle()
                )
                line?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onToggleLike != null) {
                TrackMenuLike(liked = liked, onToggle = onToggleLike, modifier = Modifier.size(LikeSize))
            }
        }
        if (links.isNotEmpty()) MenuLinks(links)
    }
}

/** A track's header: its artist and album as the line, whether or not they have chips too. */
@Composable
internal fun TrackMenuHeader(
    track: UnifiedTrack,
    links: List<TrackMenuLink>,
    liked: Boolean,
    /** Null when the track's source keeps no favourites; the heart is then absent. */
    onToggleLike: (() -> Unit)?
) {
    MenuHeader(
        artworkUrl = track.artworkUrl,
        title = track.title,
        line = listOfNotNull(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { null },
        links = links,
        liked = liked,
        onToggleLike = onToggleLike
    )
}

@Composable
private fun MenuLinks(links: List<TrackMenuLink>) {
    val scroll = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .fadeTrailingEdge(scroll)
            .horizontalScroll(scroll)
    ) {
        links.forEach { LinkChip(it) }
    }
}

@Composable
private fun LinkChip(link: TrackMenuLink) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = LINK_PRESSED_SCALE, label = "linkPress")
    Surface(
        onClick = link.onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.menuTint(),
        interactionSource = interaction,
        modifier = Modifier
            .height(LinkHeight)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 10.dp, end = 14.dp)
        ) {
            Icon(
                imageVector = if (link.album) Icons.Rounded.Album else Icons.Rounded.Person,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = link.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        }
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

private val LinkHeight = 36.dp
private val TitleWeight = FontWeight(750)

/** How much of the chip row's width the trailing fade takes. */
private const val TRAILING_FADE = 0.15f
private const val LINK_PRESSED_SCALE = 0.9f
