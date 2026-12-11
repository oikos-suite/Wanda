package com.wander.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Moving the track in its list and taking it out: two square-ish buttons for up and down, then
 * removing, which takes the rest of the row, in the error colour.
 */
@Composable
internal fun TrackMenuPlace(items: List<TrackMenuItem>, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PlaceGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(PlaceHeight)
    ) {
        items.forEach { PlaceButton(it) }
    }
}

@Composable
private fun RowScope.PlaceButton(item: TrackMenuItem) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = PLACE_PRESSED_SCALE, label = "placePress")
    val colors = MaterialTheme.colorScheme
    val width = if (item.iconOnly) Modifier.width(PlaceIconWidth) else Modifier.weight(1f)
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(PlaceCorner),
        color = colors.menuTint(),
        contentColor = if (item.danger) colors.error else colors.onSurface,
        interactionSource = interaction,
        modifier = width
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label.takeIf { item.iconOnly },
                modifier = Modifier.size(20.dp)
            )
            if (!item.iconOnly) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val PlaceHeight = 44.dp
private val PlaceGap = 6.dp
private val PlaceIconWidth = 52.dp
private val PlaceCorner = 14.dp
private const val PLACE_PRESSED_SCALE = 0.92f
