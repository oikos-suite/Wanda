package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * The heart of the track menu, in the sheet's header and in the bubble. Off, it rests in
 * [restColor] with [restCorner]s; on, it fills with the tertiary colour, its corners tighten into
 * a rounded square and the heart grows a little, all on the theme's spatial spring, so the state
 * reads at a glance. It never closes the menu. The caller sizes it.
 */
@Composable
internal fun TrackMenuLike(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    restCorner: Dp = LikeSize / 2,
    restColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    val press by rememberPressScale(interaction, pressedScale = PRESSED_SCALE, label = "likePress")
    val corner by animateDpAsState(
        targetValue = if (liked) LikedCorner else restCorner,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "likeCorner"
    )
    val heart by animateFloatAsState(
        targetValue = if (liked) LIKED_HEART_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "likeHeart"
    )
    val (container, content) = likeColors(liked, restColor)
    Surface(
        checked = liked,
        onCheckedChange = { on ->
            haptics.toggled(on)
            onToggle()
        },
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        interactionSource = interaction,
        modifier = modifier
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .instantPress(interaction)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.menu_like),
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = heart
                        scaleY = heart
                    }
            )
        }
    }
}

/** The heart's fill and ink, fading between rest and liked. */
@Composable
private fun likeColors(liked: Boolean, restColor: Color): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (liked) colors.tertiary else restColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "likeContainer"
    )
    val content by animateColorAsState(
        targetValue = if (liked) colors.onTertiary else colors.onSurface,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "likeContent"
    )
    return container to content
}

/** The header's heart: a round button this wide. */
internal val LikeSize = 44.dp
private val LikedCorner = 16.dp
private const val PRESSED_SCALE = 0.86f
private const val LIKED_HEART_SCALE = 1.15f
