package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Fades a piece of a card in while it rises a short way into place, the [order]th of a card's
 * pieces a beat after the one before, so a card assembles top to bottom instead of appearing all
 * at once. A fast start and a long soft landing. Nothing moves under reduced motion, or while a
 * card is being shared.
 */
@Composable
internal fun Modifier.replayRise(order: Int): Modifier {
    if (LocalReducedMotion.current) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order * STAGGER_MS)
        progress.animateTo(1f, tween(RISE_MS, easing = EaseOutQuart))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * RiseDistance.toPx()
    }
}

private val EaseOutQuart = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
private val RiseDistance = 28.dp
private const val RISE_MS = 700
private const val STAGGER_MS = 90L
