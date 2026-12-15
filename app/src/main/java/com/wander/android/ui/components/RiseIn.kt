package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Rises into place once, [delayMillis] after it first shows: give a run of items growing delays
 * (see [stagger]) and they arrive one after another, in the order a reader takes them in. [from] is
 * the starting scale. The Oikos design system's arrival motion, as Phalanx ships it.
 *
 * The spring is the theme's, so reduced motion is covered by the scheme swap; the delay is not, and
 * is skipped there along with the whole entrance.
 */
@Composable
internal fun Modifier.riseIn(delayMillis: Long, rise: Dp = 14.dp, from: Float = 0.96f): Modifier {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMillis)
            progress.animateTo(1f, spring)
        }
    }
    val risePx = with(LocalDensity.current) { rise.toPx() }
    return graphicsLayer {
        val value = progress.value
        transformOrigin = TransformOrigin.Center
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * risePx
        val scale = from + (1f - from) * value
        scaleX = scale
        scaleY = scale
    }
}

/** The delay of the [index]th item of a run: [step] between each. */
internal fun stagger(index: Int, step: Long = 50L): Long = index * step
