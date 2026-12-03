package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * The playful layer inside the cards: covers and faces cut into Material shapes. The layer under
 * them is `ReplayTopography`.
 */

/**
 * A cover or a face in an expressive shape.
 *
 * With no picture to show, the shape is filled in the card's own colour with the name's initial
 * on it — a bold letter is a better stand-in on a poster than a generic music-note placeholder.
 */
@Composable
internal fun ReplayShapedArt(
    url: String?,
    name: String,
    shape: RoundedPolygon,
    size: Dp,
    modifier: Modifier = Modifier,
    spinning: Boolean = false
) {
    val rotation = if (spinning) rememberSpin(ART_TURN_MS) else ({ 0f })
    val clip = shape.toShape()
    val art = modifier
        .size(size)
        .graphicsLayer { rotationZ = rotation() }

    if (url.isNullOrBlank()) {
        Box(
            modifier = art
                .clip(clip)
                .background(LocalContentColor.current.copy(alpha = INITIAL_ALPHA)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.displaySmallEmphasized,
                fontWeight = FontWeight.Black,
                // Counter-rotated so the letter stays upright while its shape turns.
                modifier = Modifier.graphicsLayer { rotationZ = -rotation() }
            )
        }
    } else {
        Artwork(
            url = url,
            contentDescription = name,
            sizeDp = size,
            shape = clip,
            crossfade = true,
            modifier = art
        )
    }
}

/**
 * A number stamped on an expressive shape, inverted: the shape in the card's content colour, the
 * text cut out in its background. The shape turns; the number stays upright.
 */
@Composable
internal fun ReplayBadge(text: String, shape: RoundedPolygon, modifier: Modifier = Modifier) {
    val rotation = rememberSpin(ART_TURN_MS)
    val clip = shape.toShape()
    Box(modifier = modifier.size(BadgeSize), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation() }
                .clip(clip)
                .background(LocalContentColor.current)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.displayMediumEmphasized,
            fontWeight = FontWeight.Black,
            color = LocalReplayContainer.current,
            maxLines = 1
        )
    }
}

/**
 * A slow, endless turn in degrees, read as a lambda so only the draw phase follows it. Zero under
 * reduced motion, and while the card is held still for sharing.
 */
@Composable
private fun rememberSpin(turnMs: Int): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val still = LocalReplayStill.current
    val transition = rememberInfiniteTransition(label = "replaySpin")
    val degrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = FullTurn,
        animationSpec = infiniteRepeatable(tween(turnMs, easing = LinearEasing), RepeatMode.Restart),
        label = "replaySpinDegrees"
    )
    // Upright in a shared picture, however far round it had turned.
    return { still.or(0f, degrees) }
}

private const val FullTurn = 360f
private const val ART_TURN_MS = 24_000
private const val INITIAL_ALPHA = 0.22f

private val BadgeSize = 176.dp
internal val ReplayHeroArt = 200.dp
internal val ReplayAvatar = 52.dp
