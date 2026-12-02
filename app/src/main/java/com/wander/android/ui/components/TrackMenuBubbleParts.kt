package com.wander.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * The copy of a long-pressed [TrackRow] that the bubble lifts: the same cover, title and line,
 * badges included, at the same padding, so it covers the original exactly as it rises and lands.
 * Its surface fades in with [fill] as it leaves the list.
 */
@Composable
internal fun LiftedRow(track: UnifiedTrack, fill: () -> Float) {
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .drawBehind { drawRect(surface, alpha = fill().coerceIn(0f, 1f)) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Artwork(
            url = track.artworkUrl,
            contentDescription = null,
            sizeDp = 52.dp,
            shape = rememberShelfArtworkShape(isPressed = false),
            modifier = Modifier.size(52.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.scrollingTitle()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (track.isLive) {
                    LiveChip(pulsing = false)
                    Spacer(Modifier.width(6.dp))
                }
                TrackDownloadBadge(track)
                Text(
                    text = track.rowSubtitle(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.scrollingTitle()
                )
            }
        }
    }
}

/**
 * The bubble: one bar of icons — the menu's [TrackMenu.quick] actions with the heart after the
 * first two, and "More" last — and, when the track sits in a list it can move in, a second,
 * narrower bar for that. Each bar unfolds downwards from its top edge, the second a beat later.
 */
@Composable
internal fun Bubble(
    menu: TrackMenu,
    liked: Boolean,
    onToggleLike: (() -> Unit)?,
    onMore: () -> Unit,
    first: () -> Float,
    second: () -> Float
) {
    val more = TrackMenuItem(Icons.Rounded.MoreHoriz, stringResource(R.string.track_menu_more), onClick = onMore)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BubbleBar(progress = first, modifier = Modifier.fillMaxWidth()) {
            menu.quick.take(LEADING_ICONS).forEachIndexed { index, item -> BubbleIcon(item, accent = index == 0) }
            if (onToggleLike != null) {
                TrackMenuLike(
                    liked = liked,
                    onToggle = onToggleLike,
                    restCorner = IconCorner,
                    restColor = Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            menu.quick.drop(LEADING_ICONS).forEach { BubbleIcon(it, accent = false) }
            BubbleIcon(more, accent = false)
        }
        if (menu.place.isNotEmpty()) {
            BubbleBar(progress = second) {
                menu.place.forEach { PlaceChip(it) }
            }
        }
    }
}

@Composable
private fun BubbleBar(progress: () -> Float, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 12.dp,
        modifier = modifier.graphicsLayer {
            val p = progress()
            val scale = BAR_START_SCALE + (1f - BAR_START_SCALE) * p
            alpha = p.coerceIn(0f, 1f)
            scaleX = scale
            scaleY = scale
            translationY = -BarDrop.toPx() * (1f - p)
            transformOrigin = TransformOrigin(BAR_ORIGIN_X, 0f)
        }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .padding(6.dp)
                .height(IconHeight),
            content = content
        )
    }
}

/** One icon of the bubble; the first is filled with the primary colour as the likeliest choice. */
@Composable
private fun RowScope.BubbleIcon(item: TrackMenuItem, accent: Boolean) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = PRESSED_SCALE, label = "bubbleIconPress")
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(IconCorner),
        color = if (accent) colors.primary else Color.Transparent,
        contentColor = if (accent) colors.onPrimary else colors.onSurface,
        interactionSource = interaction,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(22.dp))
        }
    }
}

/** One action of the place bar: an icon, with its label beside it unless it reads from the icon. */
@Composable
private fun PlaceChip(item: TrackMenuItem) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = PRESSED_SCALE, label = "placeChipPress")
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(IconCorner),
        color = Color.Transparent,
        contentColor = if (item.danger) colors.error else colors.onSurface,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = IconHeight)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = if (item.iconOnly) 12.dp else 14.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label.takeIf { item.iconOnly },
                modifier = Modifier.size(18.dp)
            )
            if (!item.iconOnly) {
                Text(text = item.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

private val IconHeight = 48.dp
private val IconCorner = 20.dp
private val BarDrop = 14.dp

/** How many of the quick actions come before the heart. */
private const val LEADING_ICONS = 2

/** Where a bar starts from as it unfolds. */
private const val BAR_START_SCALE = 0.85f
private const val PRESSED_SCALE = 0.86f

/** A bar unfolds from the middle of its top edge. */
private const val BAR_ORIGIN_X = 0.5f
