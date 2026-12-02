package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.data.model.UnifiedTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The sheet's whole body, top to bottom; scrolls when a long "More" outgrows the screen. */
@Composable
internal fun TrackMenuSheetBody(menu: TrackMenu, track: UnifiedTrack, liked: Boolean, onToggleLike: (() -> Unit)?) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
    ) {
        TrackMenuHeader(track = track, links = menu.links, liked = liked, onToggleLike = onToggleLike)
        if (menu.tiles.isNotEmpty()) TrackMenuTiles(menu.tiles)
        if (menu.place.isNotEmpty()) TrackMenuPlace(menu.place)
        TrackMenuMore(menu.more, track)
    }
}

/**
 * The track menu's one row of actions, the first filled with the theme's primary colour as the
 * reason the menu was opened. The tiles pop in one after another as the sheet arrives, a beat
 * apart, so the eye lands on the first.
 */
@Composable
internal fun TrackMenuTiles(tiles: List<TrackMenuItem>, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TileGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(TileHeight)
    ) {
        // Keyed, so a tile that arrives late (the jam's, once it loads) pops in alone.
        tiles.forEachIndexed { index, tile -> key(tile.label) { Tile(tile, index) } }
    }
}

@Composable
private fun RowScope.Tile(item: TrackMenuItem, index: Int) {
    val pop = remember { Animatable(TILE_START_SCALE) }
    val fade = remember { Animatable(0f) }
    val popSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(Unit) {
        delay(TILE_DELAY_MS + index * TILE_STAGGER_MS)
        launch { fade.animateTo(1f, fadeSpec) }
        pop.animateTo(1f, popSpec)
    }
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = TILE_PRESSED_SCALE, label = "tilePress")
    val colors = MaterialTheme.colorScheme
    val accent = index == 0
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(TileCorner),
        color = if (accent) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (accent) colors.onPrimary else colors.onSurface,
        interactionSource = interaction,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                val scale = pop.value * press
                scaleX = scale
                scaleY = scale
                alpha = fade.value
            }
            .instantPress(interaction)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp)
        ) {
            Icon(item.icon, contentDescription = null, modifier = Modifier.size(24.dp))
            val style = MaterialTheme.typography.labelMedium
            // Two lines at most, stepping its size down rather than losing its end.
            BasicText(
                text = item.label,
                style = style.copy(color = LocalContentColor.current, textAlign = TextAlign.Center),
                maxLines = 2,
                autoSize = TextAutoSize.StepBased(minFontSize = MinLabelSize, maxFontSize = style.fontSize)
            )
        }
    }
}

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

private val TileHeight = 74.dp
private val TileCorner = 22.dp
private val TileGap = 6.dp
private val MinLabelSize = 9.sp
private val PlaceHeight = 44.dp
private val PlaceGap = 3.dp
private val PlaceIconWidth = 56.dp
private val PlaceOuterCorner = 18.dp
private val PlaceInnerCorner = 6.dp

/** Where a tile starts from as the sheet arrives; it springs out to full size. */
private const val TILE_START_SCALE = 0.5f
private const val TILE_DELAY_MS = 60L
private const val TILE_STAGGER_MS = 45L
private const val TILE_PRESSED_SCALE = 0.88f
private const val PLACE_PRESSED_SCALE = 0.92f
