package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A menu's one row of actions, the first filled with the theme's primary colour as the reason the
 * menu was opened. The tiles pop in one after another as the sheet arrives, a beat apart, so the
 * eye lands on the first. Pressed, a tile rounds off under the finger. A tile that is a setting
 * rather than an errand ([TrackMenuItem.on] set) fills and tightens its corners while it is on,
 * the way the heart does.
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
    val pressed by interaction.collectIsPressedAsState()
    val look = tileLook(accent = index == 0, on = item.on == true, pressed = pressed)
    val stateLabel = item.on?.let { stringResource(if (it) R.string.track_menu_on else R.string.track_menu_off) }
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(look.corner),
        color = look.container,
        contentColor = look.content,
        interactionSource = interaction,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics { stateLabel?.let { stateDescription = it } }
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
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

private class TileLook(val container: Color, val content: Color, val corner: Dp)

@Composable
private fun tileLook(accent: Boolean, on: Boolean, pressed: Boolean): TileLook {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = when {
            accent -> colors.primary
            on -> colors.tertiary
            else -> colors.menuTint()
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "tileContainer"
    )
    val content by animateColorAsState(
        targetValue = when {
            accent -> colors.onPrimary
            on -> colors.onTertiary
            else -> colors.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "tileContent"
    )
    val corner by animateDpAsState(
        // Pressed, it rounds right off under the finger; a setting that is on tightens instead.
        targetValue = when {
            pressed -> TileCornerPressed
            on -> TileCornerOn
            else -> TileCorner
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "tileCorner"
    )
    return TileLook(container, content, corner)
}

private val TileHeight = 78.dp
private val TileCorner = 22.dp
private val TileCornerPressed = 36.dp
private val TileCornerOn = 14.dp
private val TileGap = 6.dp
private val MinLabelSize = 9.sp

/** Where a tile starts from as the sheet arrives; it springs out to full size. */
private const val TILE_START_SCALE = 0.5f

/** After the sheet has mostly risen, then one tile after another, as the mockup times them. */
private const val TILE_DELAY_MS = 160L
private const val TILE_STAGGER_MS = 50L
