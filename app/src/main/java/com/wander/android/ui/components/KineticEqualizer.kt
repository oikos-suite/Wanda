package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Kinetic dancing equalizer bars for the track that is playing.
 *
 * Three bars breathe while [isPlaying] and settle to resting dots when playback pauses.
 *
 * ## Why it is drawn, not laid out
 *
 * It used to be three `Box`es whose heights came from three infinite transitions read in
 * composition and fed into three springs retargeted every frame: the whole row recomposed and
 * re-measured at the display's refresh rate for as long as the song was on screen, and kept doing
 * so while paused, because the transitions ran either way. Now the clock and the settle are read
 * only inside the draw block, so a tick redraws these few pixels and nothing else, the clock stops
 * while paused, and it ticks at [FRAME_STEP_MS] rather than every vsync, which is plenty for bars
 * three pixels wide.
 */
@Composable
fun KineticEqualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    maxHeight: Dp = 16.dp,
    barWidth: Dp = 3.dp,
    minHeight: Dp = 3.dp
) {
    var clockMs by remember { mutableLongStateOf(0L) }
    val level = remember { Animatable(if (isPlaying) 1f else 0f) }
    val settleSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(isPlaying) {
        level.animateTo(if (isPlaying) 1f else 0f, settleSpec)
    }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        // Resumes where it paused, so the bars do not jump on play.
        val origin = withFrameMillis { it } - clockMs
        while (true) {
            clockMs = withFrameMillis { it } - origin
            delay(FRAME_STEP_MS)
        }
    }

    Canvas(modifier = modifier.size(width = barWidth * BARS.size + BAR_GAP * (BARS.size - 1), height = maxHeight)) {
        val width = barWidth.toPx()
        val gap = BAR_GAP.toPx()
        val low = minHeight.toPx()
        val travel = size.height - low
        val radius = CornerRadius(width / 2f)
        BARS.forEachIndexed { index, bar ->
            val height = low + travel * bar.at(clockMs) * level.value
            drawRoundRect(
                color = color,
                topLeft = Offset(index * (width + gap), size.height - height),
                size = Size(width, height),
                cornerRadius = radius
            )
        }
    }
}

/** One bar's swing: from [from] to [to] and back, eased, over [halfPeriodMs] each way. */
private class Bar(val from: Float, val to: Float, val halfPeriodMs: Long) {
    fun at(clockMs: Long): Float {
        val position = (clockMs % (halfPeriodMs * 2)).toFloat() / halfPeriodMs
        val fraction = if (position <= 1f) position else 2f - position
        return from + (to - from) * FastOutSlowInEasing.transform(fraction)
    }
}

private val BARS = listOf(
    Bar(from = 0.2f, to = 0.95f, halfPeriodMs = 440),
    Bar(from = 0.9f, to = 0.25f, halfPeriodMs = 330),
    Bar(from = 0.35f, to = 1.0f, halfPeriodMs = 520)
)

private val BAR_GAP = 2.dp

/** About 30 updates a second. */
private const val FRAME_STEP_MS = 33L
