package com.wander.android.ui.screens.replay

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.wander.android.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * The story's background: near-black with a holographic aurora rising from one edge, and film
 * grain over everything, like the light leaks behind Wrapped's cards.
 *
 * The aurora is nested radial gradients, red outside to a pale core, so it bands like a hologram
 * without any blur: a full-screen blur redrawn every frame costs more battery than it is worth.
 * It drifts slowly; under reduced motion, and in a shared picture, it holds still.
 */
@Composable
internal fun ReplayAurora(place: ReplayAuroraPlace, modifier: Modifier = Modifier) {
    val phase = rememberDrift()
    val grain = rememberGrain()
    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val t = phase()
        place.anchors.forEachIndexed { index, anchor ->
            val sway = sin(t + index * ANCHOR_PHASE).toFloat() * SWAY
            val centre = Offset((anchor.x + sway) * size.width, anchor.y * size.height)
            drawBands(centre, size.minDimension * place.radius * (1f + sway))
        }
        drawRect(brush = grain, alpha = GRAIN_ALPHA)
    }
}

private fun DrawScope.drawBands(centre: Offset, radius: Float) {
    Bands.forEachIndexed { band, colour ->
        val r = radius * (1f - band * BAND_STEP)
        drawCircle(
            brush = Brush.radialGradient(
                0f to colour,
                SOLID_TO to colour,
                1f to colour.copy(alpha = 0f),
                center = centre,
                radius = r
            ),
            radius = r,
            center = centre
        )
    }
}

/** A slow endless phase in radians, read in the draw phase. Zero under reduced motion. */
@Composable
private fun rememberDrift(): () -> Float {
    if (LocalReducedMotion.current) return { 0f }
    val transition = rememberInfiniteTransition(label = "replayAurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_CIRCLE,
        animationSpec = infiniteRepeatable(tween(DRIFT_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "replayAuroraPhase"
    )
    return { phase }
}

/** A small tile of seeded noise, repeated: the same grain on every card and every share. */
@Composable
private fun rememberGrain(): Brush = remember {
    val random = Random(GRAIN_SEED)
    val pixels = IntArray(GRAIN_TILE * GRAIN_TILE) {
        val alpha = random.nextInt(GRAIN_MAX_ALPHA)
        val grey = if (random.nextBoolean()) WHITE else 0
        (alpha shl ALPHA_SHIFT) or (grey shl RED_SHIFT) or (grey shl GREEN_SHIFT) or grey
    }
    val tile: ImageBitmap = Bitmap.createBitmap(pixels, GRAIN_TILE, GRAIN_TILE, Bitmap.Config.ARGB_8888)
        .asImageBitmap()
    ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

/** Outside in: the red rim, green, blue, lilac, and a pale core. */
private val Bands = listOf(
    Color(0xE6E2483D),
    Color(0xE63FB862),
    Color(0xE6467BFF),
    Color(0xE6A99DF8),
    Color(0xCCEAF2FF)
)

private const val BAND_STEP = 0.17f
private const val SOLID_TO = 0.45f
private const val SWAY = 0.05f
private const val ANCHOR_PHASE = 1.7f
private const val FULL_CIRCLE = (2 * PI).toFloat()
private const val DRIFT_MS = 16_000
private const val GRAIN_TILE = 128
private const val GRAIN_SEED = 2026
private const val GRAIN_MAX_ALPHA = 60
private const val GRAIN_ALPHA = 0.55f
private const val WHITE = 0xFF
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
