package com.wander.android.ui.screens.player.relief

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.data.model.TrackRelief
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.screens.player.ScrubTooltip
import com.wander.android.ui.screens.player.TimeLabel
import com.wander.android.ui.screens.player.formatTime
import kotlin.math.roundToInt

/**
 * The player's seek bar drawn as the track itself: its loudness along the way, played part lit,
 * refrains in the accent colour with their names above, tapped to jump to. Tap or drag sideways to
 * seek, as on the ordinary bar, with the same bubble naming the time and line under the finger.
 */
@Composable
internal fun ReliefSeekBar(
    relief: TrackRelief,
    playerConnection: PlayerConnection,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    isSeekable: Boolean,
    scrubLyricAt: ((Long) -> String?)?,
    modifier: Modifier = Modifier
) {
    val position by rememberPlaybackPosition(playerConnection, intervalMs = POSITION_INTERVAL_MS)
    val scrub = remember { ReliefScrub() }
    val haptics = rememberHaptics()
    val canSeek = isSeekable && durationMs > 0L
    val shownMs = scrub.fraction?.let { (it * durationMs).toLong() } ?: position.positionMs
    val played = if (durationMs > 0L) (shownMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val refrains = relief.refrains
    val starts = remember(refrains, durationMs) {
        refrains.map { if (durationMs > 0L) it.startMs.toFloat() / durationMs else 0f }
    }
    val seekTo = { fraction: Float ->
        scrub.land(fraction)
        haptics.settled()
        onSeek((fraction * durationMs).toLong())
    }
    val holdAt = { fraction: Float ->
        val before = scrub.held?.let { ReliefBars.refrainAt(refrains, (it * durationMs).toLong()) }
        scrub.hold(fraction)
        if (before != null && before != ReliefBars.refrainAt(refrains, (fraction * durationMs).toLong())) haptics.tick()
    }
    SettleScrub(scrub, durationMs) { position.positionMs }

    val a11y = reliefSemantics(starts, played, canSeek, seekTo)

    Column(modifier = modifier.fillMaxWidth()) {
        RefrainLabels(
            starts = starts,
            current = ReliefBars.refrainAt(refrains, shownMs),
            enabled = canSeek,
            onJump = { seekTo(starts[it]) }
        )
        ReliefTrack(
            relief = relief,
            durationMs = durationMs,
            starts = starts,
            played = played,
            scrub = scrub,
            canSeek = canSeek,
            onHold = holdAt,
            onSeek = seekTo,
            scrubLyricAt = scrubLyricAt,
            modifier = a11y
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            TimeLabel(formatTime(shownMs), modifier = Modifier.weight(1f))
            TimeLabel(if (durationMs > 0L) formatTime(durationMs) else "--:--")
        }
    }
}

/**
 * What a screen reader hears and can do: the position, setting it, and one action per refrain to
 * jump there, since the labels on screen can hide one another.
 */
@Composable
private fun reliefSemantics(
    starts: List<Float>,
    played: Float,
    canSeek: Boolean,
    seekTo: (Float) -> Unit
): Modifier {
    val description = stringResource(R.string.relief_position_a11y)
    val labels = starts.indices.map { stringResource(R.string.relief_jump_a11y, it + 1) }
    val jumps = labels.mapIndexed { index, label ->
        CustomAccessibilityAction(label) {
            seekTo(starts[index])
            true
        }
    }
    return Modifier.semantics {
        contentDescription = description
        progressBarRangeInfo = ProgressBarRangeInfo(played, 0f..1f)
        if (canSeek) {
            setProgress { value ->
                seekTo(value.coerceIn(0f, 1f))
                true
            }
            customActions = jumps
        }
    }
}

/** The bars themselves, with the gestures and the scrub bubble. */
@Composable
private fun ReliefTrack(
    relief: TrackRelief,
    durationMs: Long,
    starts: List<Float>,
    played: Float,
    scrub: ReliefScrub,
    canSeek: Boolean,
    onHold: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    scrubLyricAt: ((Long) -> String?)?,
    modifier: Modifier = Modifier
) {
    var width by remember { mutableIntStateOf(0) }
    val count = with(LocalDensity.current) { (width / BarPitch.toPx()).toInt() }
    val heights = remember(relief, durationMs, count) {
        ReliefBars.spread(ReliefBars.heights(relief.levels, relief.coveredMs, durationMs, count))
    }
    val sung = remember(relief, durationMs, count) { ReliefBars.inRefrain(relief.refrains, durationMs, count) }
    val painter = ReliefPainter(
        bar = MaterialTheme.colorScheme.onSurface,
        refrain = MaterialTheme.colorScheme.primary,
        playhead = MaterialTheme.colorScheme.onSurface
    )
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .onSizeChanged { width = it.width }
            .reliefScrubbing(canSeek, mirrored, scrub, onHold, onSeek)
            .drawBehind { with(painter) { paint(heights, sung, starts, played, mirrored) } }
    ) {
        val held = scrub.held
        val heldMs = ((held ?: played) * durationMs).toLong()
        Box(Modifier.offset { IntOffset((played * width).roundToInt(), 0) }) {
            ScrubTooltip(
                visible = held != null,
                time = formatTime(heldMs),
                line = if (held != null) scrubLyricAt?.invoke(heldMs) else null,
                fraction = played,
                barWidthPx = { width },
                thumbInset = 0.dp
            )
        }
    }
}

/** Tall enough to read the shape and to land a finger on; a little under the ordinary slider's. */
private val TrackHeight = 40.dp
private const val POSITION_INTERVAL_MS = 250L
