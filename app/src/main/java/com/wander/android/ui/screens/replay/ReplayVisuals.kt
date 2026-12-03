package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.theme.LocalReducedMotion

// The pictures inside the cards: covers and faces, square or cut into a Material shape. The layer
// under them is `ReplayAurora`.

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
 * A square cover or face, the way Wrapped lays them out: no rounding, no frame. With no picture,
 * the accent at low strength with the name's initial on it.
 */
@Composable
internal fun ReplaySquareArt(url: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    if (url.isNullOrBlank()) {
        Box(
            modifier = modifier
                .size(size)
                .background(LocalContentColor.current.copy(alpha = INITIAL_ALPHA)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = ReplayTitle.copy(fontSize = ReplayTitle.fontSize * (size / SquareInitialScale)),
                color = LocalContentColor.current
            )
        }
    } else {
        Artwork(
            url = url,
            contentDescription = name,
            sizeDp = size,
            shape = RectangleShape,
            crossfade = true,
            modifier = modifier.size(size)
        )
    }
}

/**
 * A slow, endless turn in degrees, read as a lambda so only the draw phase follows it. Zero under
 * reduced motion.
 */
@Composable
internal fun rememberSpin(turnMs: Int): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val transition = rememberInfiniteTransition(label = "replaySpin")
    val degrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(turnMs, easing = LinearEasing), RepeatMode.Restart),
        label = "replaySpinDegrees"
    )
    return { degrees }
}

private const val FULL_TURN = 360f
private const val ART_TURN_MS = 24_000
private const val INITIAL_ALPHA = 0.22f

/** A square of this size carries the initial at the title's own size. */
private val SquareInitialScale = 96.dp
