package com.wander.android.ui.screens.replay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos

/**
 * Holds the story's card still for its picture.
 *
 * A shared card used to be whatever frame was on screen when Share was pressed: a cover part-way
 * round its turn, a number still counting, the holographic edge mid-sweep. While [held], every
 * moving thing on a card shows its resting state instead (covers upright, numbers at their total,
 * bars full), so the picture is the card itself rather than a moment of it. [recording] is the one
 * frame the card is drawn into the picture, so the screen does not pay for recording every frame.
 */
@Stable
internal class ReplayStill {
    var held by mutableStateOf(false)
        private set
    var recording by mutableStateOf(false)
        private set

    /**
     * Holds the card still, records one frame of it, and hands it to [take] while still held.
     * Let go afterwards whatever happens, so the story moves again behind the share sheet.
     */
    suspend fun <T> capture(take: suspend () -> T): T {
        held = true
        try {
            // The still state reaches composition, then the draw, before anything is recorded.
            repeat(SETTLE_FRAMES) { withFrameNanos { } }
            recording = true
            repeat(SETTLE_FRAMES) { withFrameNanos { } }
            return take()
        } finally {
            recording = false
            held = false
        }
    }

    /** [value] as it moves, or [rest] while the card is held still. */
    fun or(rest: Float, value: Float): Float = if (held) rest else value

    private companion object {
        const val SETTLE_FRAMES = 2
    }
}

internal val LocalReplayStill = staticCompositionLocalOf { ReplayStill() }
