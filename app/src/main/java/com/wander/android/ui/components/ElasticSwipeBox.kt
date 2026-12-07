package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** Which way a row is being swiped, in reading order. */
enum class SwipeSide { START, END }

/** How far the rubber band lets a row travel, as a fraction of its width. */
private const val STRETCH_LIMIT = 0.55f

/**
 * Where each step of a side begins, as finger travel over the row's width: the first, then the
 * second. Finger travel rather than the drawn offset, because the rubber band slows the row so
 * much toward its limit that a second step measured on it sat out of reach.
 */
private val StepFractions = floatArrayOf(0.28f, 0.55f)

/** A flick this fast (px/s) toward a side fires its first step however short the pull. */
private const val FLING_VELOCITY = 1500f

/** A little bounce back past rest on release — the feel of the system back arrow letting go. */
private val ReturnSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Which step of its side a pull of [travel] px on a row [width] px wide has reached: 0 short of
 * the first, then 1, 2… up to the [steps] the side has.
 */
internal fun swipeStep(travel: Float, width: Int, steps: Int): Int {
    if (width <= 0) return 0
    val reached = StepFractions.count { abs(travel) >= it * width }
    return minOf(reached, steps)
}

/**
 * A row that can be swiped sideways with rubber-band resistance: it tracks the finger closely at
 * first and stiffens the further it is pulled ([rubberBand]). Each side holds up to two actions,
 * nearest first: the pull ticks as it passes into each step and back out of it, and on release the
 * step it rests in fires — a flick fires the first — before the row springs back with a small
 * bounce. Every action is a shortcut that leaves the row in place; removing a row is
 * [androidx.compose.material3.SwipeToDismissBox]'s job.
 *
 * [start] holds the actions of a pull that uncovers the row's start side, rightward in
 * left-to-right, and [end] those of the other way; an empty side does not move at all.
 * [background] is drawn behind the row and told which side is showing, which step it has reached
 * and how far toward the first step the row has got (0..1), so it can grow into the action rather
 * than just appear. While the row springs back after a step fired, that step stays the one drawn
 * and the progress falls with the row, so the action fades back under it rather than cutting.
 */
@Composable
fun ElasticSwipeBox(
    start: List<() -> Unit>,
    end: List<() -> Unit>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: @Composable BoxScope.(side: SwipeSide?, step: Int, progress: Float) -> Unit = { _, _, _ -> },
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var raw by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(0) }
    // The side the row was let go on and the step that fired there (0 for none), still drawn
    // while the row springs back.
    var settling by remember { mutableStateOf<Pair<SwipeSide, Int>?>(null) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)

    fun sideOf(value: Float): SwipeSide? = when {
        value == 0f -> null
        (value > 0f) != rtl -> SwipeSide.START
        else -> SwipeSide.END
    }

    fun stepsOf(side: SwipeSide?) = when (side) {
        SwipeSide.START -> currentStart
        SwipeSide.END -> currentEnd
        null -> emptyList()
    }

    fun stepAt(travel: Float) = swipeStep(travel, width, stepsOf(sideOf(travel)).size)

    val dragState = rememberDraggableState { delta ->
        val next = raw + delta
        // A side with no action does not move at all, rather than stretching toward nothing.
        if (stepsOf(sideOf(next)).isEmpty()) {
            raw = 0f
        } else {
            val before = stepAt(raw)
            raw = next
            if (stepAt(raw) != before) haptics.heldDown()
        }
        scope.launch { offset.snapTo(rubberBand(raw, width * STRETCH_LIMIT)) }
    }

    Box(modifier = modifier.onSizeChanged { width = it.width }) {
        // Released, the row keeps the side it was let go on until it rests, so its bounce past
        // the middle never shows the other side's action, nor moves this one's name across.
        val released = settling?.takeIf { raw == 0f }
        val side = released?.first ?: sideOf(offset.value)
        // From where the row is drawn rather than where the finger is, so that as the row springs
        // back the ground fades with it instead of vanishing from under it at release.
        val first = rubberBand(width * StepFractions[0], width * STRETCH_LIMIT)
        val progress = if (first <= 0f) 0f else (abs(offset.value) / first).coerceIn(0f, 1f)
        val step = released?.second ?: stepAt(raw)
        Box(modifier = Modifier.matchParentSize()) { background(side, step, progress) }
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offset.value }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    onDragStopped = { velocity ->
                        // From the finger's own travel, not `offset.value`: the drawn offset is
                        // snapped in launched coroutines and trails a fast swipe, so a flick that
                        // had already ticked past a step was read as short of it and bounced back
                        // instead of firing.
                        val travel = raw
                        raw = 0f
                        offset.snapTo(rubberBand(travel, width * STRETCH_LIMIT))
                        val steps = stepsOf(sideOf(travel))
                        val flung = abs(velocity) > FLING_VELOCITY && sign(velocity) == sign(travel)
                        val step = swipeStep(travel, width, steps.size).let { if (it == 0 && flung) 1 else it }
                        if (step > 0) {
                            haptics.confirmed()
                            steps[step - 1]()
                        }
                        settling = sideOf(travel)?.let { it to step }
                        try {
                            offset.animateTo(0f, ReturnSpring, velocity)
                        } finally {
                            settling = null
                        }
                    }
                ),
            content = content
        )
    }
}
