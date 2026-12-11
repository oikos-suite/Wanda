package com.wander.android.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.util.lerp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

/**
 * Everything that moves in a [LivingSheet]: how far it has risen ([shown]), how far its cover has
 * flown from the row into the header ([flight]), how far a finger has pulled it down ([drag]) and
 * how far a back swipe has shrunk it ([back]). Closing runs all of them home together, the cover
 * flying back into its row — unless the row has gone, or a carry took the cover, when it rides
 * down with the sheet instead.
 */
@Stable
internal class LivingSheetMotion(
    private val scope: CoroutineScope,
    private val anchor: TrackMenuAnchor?,
    private val pressed: PressedRow?,
    private val specs: SheetSpecs
) {
    val shown = Animatable(0f)
    val flight = Animatable(0f)
    val back = Animatable(0f)
    var drag by mutableFloatStateOf(0f)
        private set

    /** The sheet's height as last laid out, in pixels: how far down it starts and ends. */
    var height by mutableFloatStateOf(0f)
    var closing by mutableStateOf(false)
        private set

    /** Whether a carry took the cover away under the finger: it is no longer the sheet's to draw. */
    var handedOff by mutableStateOf(false)
        private set
    private var settling: Job? = null

    /** How far down the sheet is drawn from where it rests, in pixels, at [height]. */
    fun offset(height: Float = this.height): Float = (1f - shown.value) * height + drag

    fun scale(): Float = lerp(1f, BACK_MIN_SCALE, backResistance(back.value))

    /**
     * Raises the sheet and flies the cover in, taking it out of its row for as long as it is away.
     * The sheet's window shows a frame or two after the press, so nothing moves, and the row keeps
     * its cover, until that window has [laidOut] the sheet: the cover never blinks out between them.
     */
    suspend fun open(laidOut: () -> Boolean) {
        snapshotFlow { height > 0f && laidOut() }.first { it }
        if (closing) return
        pressed?.let { row -> anchor?.hide(row.token) { if (closing) flight.value * ROW_VEIL else 1f } }
        coroutineScope {
            launch { flight.animateTo(1f, specs.travel) }
            shown.animateTo(1f, specs.travel)
        }
    }

    fun close(onClosed: () -> Unit) {
        if (closing) return
        closing = true
        settling?.cancel()
        val flies = !handedOff && pressed?.cover?.invoke() != null
        scope.launch {
            listOf(
                launch { back.animateTo(0f, specs.settle) },
                launch { if (flies) flight.animateTo(0f, specs.travel) },
                launch { shown.animateTo(0f, specs.travel) }
            ).joinAll()
            pressed?.let { anchor?.show(it.token) }
            onClosed()
        }
    }

    /** A carry took the cover: it goes back to its row at once, under the finger, and the sheet falls. */
    fun handOff(onClosed: () -> Unit) {
        handedOff = true
        pressed?.let { anchor?.show(it.token) }
        close(onClosed)
    }

    fun dragBy(delta: Float) {
        if (closing) return
        settling?.cancel()
        drag = (drag + delta).coerceAtLeast(0f)
    }

    /** The finger let go at [velocity] pixels a second, downward positive: close, or spring back up. */
    fun release(velocity: Float, dismissVelocity: Float, onClosed: () -> Unit) {
        if (closing || drag == 0f) return
        if (drag > height * DISMISS_FRACTION || velocity > dismissVelocity) {
            close(onClosed)
        } else {
            settling = scope.launch { animate(drag, 0f, animationSpec = specs.settle) { value, _ -> drag = value } }
        }
    }

    /**
     * Lets a scrolled list in the sheet pull the sheet down once it is at its top, and push it back
     * up before it scrolls again, as the platform's sheets do.
     */
    fun nestedScroll(dismissVelocity: Float, onClosed: () -> Unit) = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y >= 0f || drag == 0f) return Offset.Zero
            val taken = available.y.coerceAtLeast(-drag)
            dragBy(taken)
            return Offset(0f, taken)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (drag == 0f) return Velocity.Zero
            release(available.y, dismissVelocity, onClosed)
            return available
        }
    }
}

/** The springs a [LivingSheet] moves on, from the theme. */
internal class SheetSpecs(
    val travel: FiniteAnimationSpec<Float>,
    val settle: FiniteAnimationSpec<Float>
)

@Composable
internal fun rememberLivingSheetMotion(anchor: TrackMenuAnchor?, pressed: PressedRow?): LivingSheetMotion {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    // Up and down on the same slow spatial spring, which settles with a little give, as the
    // mockup's sheet and cover do both ways.
    val specs = SheetSpecs(
        travel = motion.slowSpatialSpec(),
        settle = motion.fastSpatialSpec()
    )
    return remember(anchor, pressed) { LivingSheetMotion(scope, anchor, pressed, specs) }
}

/** A back swipe shrinks the sheet toward its foot as the finger goes, as every sheet does ([WandaSheet]). */
@Composable
internal fun SheetBackHandler(motion: LivingSheetMotion, onClosed: () -> Unit) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val cancelSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    PredictiveBackHandler(enabled = !motion.closing) { progress ->
        // Whether a finger drove this back at all: a back key completes it without a single event.
        var swiped = false
        try {
            progress.collect {
                swiped = true
                motion.back.snapTo(it.progress)
            }
            if (swiped) haptics.settled()
            motion.close(onClosed)
        } catch (_: CancellationException) {
            scope.launch { motion.back.animateTo(0f, cancelSpec) }
        }
    }
}

/** How small the sheet gets at the far end of a back swipe, as [WandaSheet] does. */
private const val BACK_MIN_SCALE = 0.9f

/** Pulled down past this share of its height, the sheet closes when let go. */
private const val DISMISS_FRACTION = 0.25f

/**
 * How quickly the row's cover comes back as the flying one lands: fully drawn by the last third
 * of the way, so the hand-back is over before the flying cover goes.
 */
private const val ROW_VEIL = 3f
