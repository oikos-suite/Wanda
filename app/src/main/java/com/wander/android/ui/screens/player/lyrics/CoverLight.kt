package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.screens.player.face.PlayerFaces
import com.wander.android.ui.theme.CoverLights
import com.wander.android.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The room the lyrics are read in, lit by the cover's colours. The lights move round one notch for
 * each line and then rest: nothing on this screen drifts while a line is held.
 */
@Composable
internal fun CoverLight(lights: CoverLights, faces: PlayerFaces, modifier: Modifier = Modifier) {
    val line = faces.litLine
    val turn = remember { Animatable(line.toFloat()) }
    val still = LocalReducedMotion.current
    LaunchedEffect(line, still) {
        // Unseen, or asked to keep still: wherever it lands is as good as anywhere else.
        if (still || faces.lyrics < SEEN_FROM) turn.snapTo(line.toFloat()) else turn.animateTo(line.toFloat(), Notch)
    }
    val ground = fading(lights.ground)
    val colors = lights.lights.map { fading(it) }
    Canvas(modifier) {
        drawRect(ground.value)
        val radius = size.width * LIGHT_RADIUS
        colors.forEachIndexed { index, color ->
            val angle = turn.value * NOTCH + index * QUARTER_TURN
            val center = Offset(
                size.width / 2f + cos(angle) * size.width * REACH_ACROSS,
                size.height / 2f + sin(angle) * size.height * REACH_DOWN
            )
            val swell = LARGEST + SWELL * sin(turn.value * SWELL_PACE + index * 2f)
            val reach = radius * lerp(SMALLEST, swell, faces.lyrics)
            drawCircle(
                Brush.radialGradient(listOf(color.value, color.value.copy(alpha = 0f)), center, reach),
                reach,
                center
            )
        }
        drawRect(lerp(ground.value, Color.Black, VEIL_DEPTH), alpha = VEIL)
    }
}

@Composable
private fun fading(color: Color): State<Color> =
    animateColorAsState(color, MaterialTheme.motionScheme.slowEffectsSpec(), label = "coverLight")

/** Slow enough to read as light, and quickest at first, so it keeps up with lines dragged past. */
private val Notch = tween<Float>(durationMillis = 900, easing = LinearOutSlowInEasing)

private const val SEEN_FROM = 0.1f

/** In radians: a little over an eighth of a turn, so that no two lines in a row look alike. */
private const val NOTCH = 0.95f
private const val QUARTER_TURN = PI.toFloat() / 2f
private const val LIGHT_RADIUS = 0.667f
private const val REACH_ACROSS = 0.436f
private const val REACH_DOWN = 0.344f
private const val SMALLEST = 0.3f
private const val LARGEST = 1.15f
private const val SWELL = 0.2f
private const val SWELL_PACE = 1.3f

/** The light is seen through a veil halfway from the ground to black, which keeps white readable. */
private const val VEIL_DEPTH = 0.5f
private const val VEIL = 0.38f
