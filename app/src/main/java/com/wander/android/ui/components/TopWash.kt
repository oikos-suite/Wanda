package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * A soft glow of [color] spreading down from the top edge, behind everything else on the screen.
 *
 * It gives a screen the colour of what it is about (an album's cover, the song playing) without
 * putting that colour under any text: it is gone by the time the first rows start. A new colour
 * blends in on the theme's slow effects spring rather than switching.
 */
@Composable
internal fun Modifier.topWash(color: Color): Modifier {
    val background = MaterialTheme.colorScheme.background
    val strength = if (background.luminance() < HALF) DARK_STRENGTH else LIGHT_STRENGTH
    val wash by animateColorAsState(
        targetValue = color.copy(alpha = strength),
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "topWash"
    )
    return drawBehind {
        val radius = size.width * REACH
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to wash,
                    MID_STOP to wash.copy(alpha = wash.alpha * MID_FADE),
                    1f to Color.Transparent
                ),
                center = Offset(size.width / 2f, -radius * LIFT),
                radius = radius
            )
        )
    }
}

/** How far the glow reaches, as a share of the screen's width. */
private const val REACH = 1.15f

/** How far above the top edge its centre sits, as a share of its reach. */
private const val LIFT = 0.08f
private const val MID_STOP = 0.45f
private const val MID_FADE = 0.55f
private const val HALF = 0.5f
private const val DARK_STRENGTH = 0.42f
private const val LIGHT_STRENGTH = 0.28f
