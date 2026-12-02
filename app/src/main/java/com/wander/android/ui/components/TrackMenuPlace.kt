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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Moving the track in its list and taking it out, as one connected group of buttons: the outer
 * corners round, the inner ones tight, removing in the error colour.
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
        items.forEachIndexed { index, item -> PlaceButton(item, placeShape(index, items.size)) }
    }
}

@Composable
private fun RowScope.PlaceButton(item: TrackMenuItem, shape: Shape) {
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = PLACE_PRESSED_SCALE, label = "placePress")
    val colors = MaterialTheme.colorScheme
    val width = if (item.iconOnly) Modifier.width(PlaceIconWidth) else Modifier.weight(1f)
    Surface(
        onClick = item.onClick,
        shape = shape,
        color = colors.surfaceContainerHighest,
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
                modifier = Modifier.size(18.dp)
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

private fun placeShape(index: Int, count: Int): Shape {
    val start = if (index == 0) PlaceOuterCorner else PlaceInnerCorner
    val end = if (index == count - 1) PlaceOuterCorner else PlaceInnerCorner
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

private val PlaceHeight = 44.dp
private val PlaceGap = 3.dp
private val PlaceIconWidth = 56.dp
private val PlaceOuterCorner = 18.dp
private val PlaceInnerCorner = 6.dp
private const val PLACE_PRESSED_SCALE = 0.92f
