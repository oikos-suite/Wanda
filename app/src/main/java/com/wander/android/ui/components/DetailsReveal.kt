package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * How far a list of tracks has been pulled left to show each row's details, shared by every row
 * in it. [offset] is 0 at rest and down to about minus [width] while pulled.
 *
 * Pulled with two fingers, because one finger sideways on a row already plays it next or queues
 * it. On release it springs back on the theme's spatial spring.
 */
@Stable
internal class DetailsReveal(private val scope: CoroutineScope, val width: Float) {
    private val settle = Animatable(0f)
    private var pull by mutableFloatStateOf(0f)
    private var dragging by mutableStateOf(false)
    var spec: AnimationSpec<Float>? = null

    val offset: Float get() = if (dragging) resisted(pull) else settle.value

    /** How much of the details is out, from 0 to 1. */
    val progress: Float get() = (-offset / width).coerceIn(0f, 1f)

    fun dragBy(dx: Float) {
        if (!dragging) {
            pull = settle.value
            dragging = true
        }
        pull = (pull + dx).coerceAtMost(0f)
    }

    fun release() {
        if (!dragging) return
        val from = resisted(pull)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            settle.snapTo(from)
            dragging = false
            spec?.let { settle.animateTo(0f, it) } ?: settle.snapTo(0f)
        }
    }

    /** Past the column's width the list still follows, at a fifth of the finger's pace. */
    private fun resisted(raw: Float): Float = if (raw >= -width) raw else -width + (raw + width) * OVERPULL

    private companion object {
        const val OVERPULL = 0.2f
    }
}

internal val LocalDetailsReveal = staticCompositionLocalOf<DetailsReveal?> { null }

/**
 * Lets the track list in [content] be pulled left with two fingers to show what each row plays
 * from: format, source and whether it is on the phone. One finger is left entirely to the list
 * and to the rows' own swipes.
 */
@Composable
internal fun TrackDetailsHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val width = with(LocalDensity.current) { DETAILS_WIDTH.dp.toPx() }
    val reveal = remember(scope, width) { DetailsReveal(scope, width) }
    reveal.spec = MaterialTheme.motionScheme.defaultSpatialSpec()
    Box(propagateMinConstraints = true, modifier = modifier.twoFingerPull(reveal)) {
        CompositionLocalProvider(LocalDetailsReveal provides reveal, content = content)
    }
}

private fun Modifier.twoFingerPull(reveal: DetailsReveal): Modifier = pointerInput(reveal) {
    val gesture = TwoFingerPull(reveal, viewConfiguration.touchSlop)
    awaitPointerEventScope {
        while (true) gesture.onEvent(awaitPointerEvent(PointerEventPass.Initial).changes)
    }
}

/**
 * Reads the list's pointers before the list and its rows do. Two fingers moving mostly sideways
 * past the touch slop pull the reveal and keep their motion from the rows' swipes and the list;
 * anything else is left alone.
 */
private class TwoFingerPull(private val reveal: DetailsReveal, private val slop: Float) {
    private var travelX = 0f
    private var travelY = 0f
    private var horizontal: Boolean? = null

    fun onEvent(changes: List<PointerInputChange>) {
        val down = changes.filter { it.pressed && it.previousPressed }
        if (down.size < 2) {
            reveal.release()
            travelX = 0f
            travelY = 0f
            horizontal = null
            return
        }
        val dx = down.map { it.position.x - it.previousPosition.x }.average().toFloat()
        val dy = down.map { it.position.y - it.previousPosition.y }.average().toFloat()
        if (horizontal == null) {
            travelX += dx
            travelY += dy
            if (abs(travelX) > slop || abs(travelY) > slop) horizontal = abs(travelX) > abs(travelY)
        }
        if (horizontal == true) {
            reveal.dragBy(dx)
            down.forEach { it.consume() }
        }
    }
}

/** Wide enough for "FLAC 24/96" and a source's name on one line each. */
internal const val DETAILS_WIDTH = 124
