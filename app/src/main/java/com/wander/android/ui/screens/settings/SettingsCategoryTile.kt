package com.wander.android.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.GroupedOuterRadius
import com.wander.android.ui.components.rememberHaptics

/**
 * One page of settings as a tile on the hub, as the Oikos design system lays settings out: the
 * page's icon on a square in its [SettingsCategory.tone], its name, and two lines on what it holds.
 *
 * It answers the finger twice, both on the theme's fast spatial spring: the whole tile sinks a
 * little, and the icon's square rounds further towards a circle while it is held.
 */
@Composable
internal fun SettingsCategoryTile(category: SettingsCategory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = rememberHaptics()
    val scale by animateFloatAsState(
        targetValue = if (pressed) TILE_PRESSED_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "settingsTileScale"
    )
    Surface(
        onClick = {
            haptics.settled()
            onClick()
        },
        shape = TileShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = interaction,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Column(Modifier.padding(all = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryIcon(category, pressed)
            Text(
                text = stringResource(category.label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(category.subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The page's icon in [ToneInk] on a square of its tone, rounding towards a circle while pressed. */
@Composable
private fun CategoryIcon(category: SettingsCategory, pressed: Boolean) {
    val round by animateIntAsState(
        targetValue = if (pressed) PRESSED_ROUND else REST_ROUND,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "settingsTileIconRound"
    )
    Surface(shape = RoundedCornerShape(percent = round), color = category.tone, contentColor = ToneInk) {
        Box(Modifier.size(IconSquare), contentAlignment = Alignment.Center) {
            Icon(category.icon, contentDescription = null, modifier = Modifier.size(IconGlyph))
        }
    }
}

private val TileShape = RoundedCornerShape(GroupedOuterRadius)
private val IconSquare = 44.dp
private val IconGlyph = 22.dp
private const val TILE_PRESSED_SCALE = 0.95f
private const val REST_ROUND = 40
private const val PRESSED_ROUND = 50
