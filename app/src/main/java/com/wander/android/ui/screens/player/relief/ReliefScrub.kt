package com.wander.android.ui.screens.player.relief

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Where a finger has put the relief's playhead, which outranks the player's position: [held] while
 * the finger is down, then [landed] once let go, kept until the player reports it got there, so the
 * playhead does not jump back to the old position for the moment a seek takes.
 */
@Stable
internal class ReliefScrub {
    var held by mutableStateOf<Float?>(null)
        private set
    var landed by mutableStateOf<Float?>(null)
        private set

    /** The playhead's place, 0 to 1, while the finger's choice outranks the player's position. */
    val fraction: Float? get() = held ?: landed

    fun hold(at: Float) {
        held = at
    }

    fun land(at: Float) {
        held = null
        landed = at
    }

    fun drop() {
        held = null
    }

    fun settled() {
        landed = null
    }
}

/**
 * Tap to seek, or drag sideways to scrub and seek on letting go; vertical drags are left to the
 * player sheet. [onHold] hears every place the finger passes, [onSeek] the one it lets go on.
 * Both are read as they are when called, so a new duration never restarts a drag in progress.
 */
@Composable
internal fun Modifier.reliefScrubbing(
    enabled: Boolean,
    mirrored: Boolean,
    scrub: ReliefScrub,
    onHold: (Float) -> Unit,
    onSeek: (Float) -> Unit
): Modifier {
    val hold by rememberUpdatedState(onHold)
    val seek by rememberUpdatedState(onSeek)
    return if (!enabled) {
        this
    } else {
        pointerInput(scrub, mirrored) {
            detectTapGestures { seek(fractionAt(it.x, size.width, mirrored)) }
        }.pointerInput(scrub, mirrored) {
            detectHorizontalDragGestures(
                onDragStart = { hold(fractionAt(it.x, size.width, mirrored)) },
                onDragEnd = { scrub.held?.let(seek) },
                onDragCancel = scrub::drop,
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    hold(fractionAt(change.position.x, size.width, mirrored))
                }
            )
        }
    }
}

/** Lets the playhead go back to the player's position once [positionMs] reaches where it landed. */
@Composable
internal fun SettleScrub(scrub: ReliefScrub, durationMs: Long, positionMs: () -> Long) {
    val landed = scrub.landed
    val position by rememberUpdatedState(positionMs)
    LaunchedEffect(landed) {
        if (landed != null) {
            val targetMs = landed * durationMs
            withTimeoutOrNull(SETTLE_TIMEOUT_MS) {
                snapshotFlow { position() }.first { abs(it - targetMs) < SETTLE_TOLERANCE_MS }
            }
            scrub.settled()
        }
    }
}

private fun fractionAt(x: Float, width: Int, mirrored: Boolean): Float {
    val along = if (width > 0) (x / width).coerceIn(0f, 1f) else 0f
    return if (mirrored) 1f - along else along
}

/** The seek bar's own settle rule: within this of the target counts as arrived... */
private const val SETTLE_TOLERANCE_MS = 400L

/** ...and after this long the player is taken not to be going there at all. */
private const val SETTLE_TIMEOUT_MS = 1500L
