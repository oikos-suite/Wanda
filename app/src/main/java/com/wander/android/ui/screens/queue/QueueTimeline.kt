package com.wander.android.ui.screens.queue

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import java.util.Date
import java.util.TimeZone

/**
 * The queue drawn against the clock: what is left of the playing track, then every upcoming one,
 * each a block as tall as it is long, with the time down the side and a stop line at the bottom
 * that can be dragged up to end the evening after an earlier track.
 *
 * [progress] morphs it from the list it replaces: at 0 every upcoming block sits where its row
 * sat in the Up next list, full height with its cover; at 1 it sits at its time. The playing
 * track has no row in that list, so its block only fades in. The clock marks and the stop line
 * fade in with it.
 *
 * The whole queue fits the drawer when it can. A queue too long for that keeps a readable minimum
 * height per minute and scrolls, and only the blocks on screen are composed.
 */
@Composable
internal fun QueueTimeline(
    spans: List<TimelineSpan>,
    kept: Int,
    nowWallMs: Long,
    progress: Float,
    end: TimelineTail,
    onStop: (kept: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalMs = spans.last().endMs.coerceAtLeast(1L)
        val fit = (maxHeight - TimelineTop - TimelineBottom).value / totalMs
        val scale = TimelineScale(maxOf(fit, MIN_DP_PER_MINUTE / MINUTE_MS))
        val leading = if (spans.first().entry.role == QueueItemRole.CURRENT) 1 else 0
        val listHeight = ListTop + (RowHeight + RowGap) * (spans.size - leading)
        val contentHeight = maxOf(scale.at(totalMs) + TimelineBottom, lerp(listHeight, 0.dp, progress))
        val viewport = maxHeight
        val density = LocalDensity.current
        val scrolled = with(density) { scroll.value.toDp() }

        Box(modifier = Modifier.fillMaxWidth().verticalScroll(scroll).height(contentHeight)) {
            ClockMarks(nowWallMs, totalMs, scale, progress)
            spans.forEachIndexed { index, span ->
                val frame = blockFrame(span, index - leading, scale, progress)
                val onScreen = frame.top + frame.height >= scrolled && frame.top <= scrolled + viewport
                if (onScreen) {
                    TimelineBlock(
                        span = span,
                        frame = frame,
                        progress = progress,
                        dimmed = index >= kept
                    )
                }
            }
            TimelineStopLine(
                spans = spans,
                kept = kept,
                scale = scale,
                nowWallMs = nowWallMs,
                progress = progress,
                end = end,
                onStop = onStop
            )
        }
    }
}

/** Where a block sits, between its list row ([listIndex], or -1 for the playing track) and its time. */
private fun blockFrame(span: TimelineSpan, listIndex: Int, scale: TimelineScale, progress: Float): BlockFrame {
    val top = scale.at(span.startMs)
    val height = maxOf(scale.length(span.lengthMs) - BlockGap, MinBlockHeight)
    if (listIndex < 0) return BlockFrame(top, height, TimelineStart)
    val rowTop = ListTop + (RowHeight + RowGap) * listIndex
    return BlockFrame(
        top = lerp(rowTop, top, progress),
        height = lerp(RowHeight, height, progress),
        start = lerp(ListStart, TimelineStart, progress)
    )
}

/** The local clock every ten minutes (or half hour, or hour) down the left edge. */
@Composable
private fun ClockMarks(nowWallMs: Long, totalMs: Long, scale: TimelineScale, progress: Float) {
    val context = LocalContext.current
    val clock = remember(context) { DateFormat.getTimeFormat(context) }
    val zoneOffset = TimeZone.getDefault().getOffset(nowWallMs).toLong()
    val marks = remember(nowWallMs, zoneOffset, totalMs) {
        clockTicks(nowWallMs, zoneOffset, totalMs, tickStepMs(totalMs))
    }
    marks.forEach { offsetMs ->
        Text(
            text = clock.format(Date(nowWallMs + offsetMs)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .offset(x = ClockMarkStart, y = scale.at(offsetMs) - ClockMarkHalfHeight)
                .graphicsLayer { alpha = progress }
        )
    }
}

/** Dp per millisecond of queue, with the timeline's top inset applied to positions. */
@Immutable
internal class TimelineScale(private val dpPerMs: Float) {
    /** The y of a moment [offsetMs] from now. */
    fun at(offsetMs: Long): Dp = TimelineTop + length(offsetMs)

    /** The height of [lengthMs] of music. */
    fun length(lengthMs: Long): Dp = (lengthMs * dpPerMs).dp

    /** The moment from now that sits at [y]. */
    fun timeAt(y: Dp): Long = ((y - TimelineTop).value / dpPerMs).toLong()
}

/** A block's place in the timeline's box. */
@Immutable
internal data class BlockFrame(val top: Dp, val height: Dp, val start: Dp)

/** The timeline's insets inside the drawer, and the gutter the clock marks sit in. */
internal val TimelineTop = 14.dp
private val TimelineBottom = 32.dp
internal val TimelineStart = 60.dp
internal val TimelineEnd = 16.dp
private val ClockMarkStart = 16.dp
private val ClockMarkHalfHeight = 8.dp

/** The Up next list's rows, which the blocks start from: see `QueueUpNext` and `TrackRow`. */
private val ListTop = 4.dp
private val ListStart = 16.dp
private val RowHeight = 68.dp
private val RowGap = 2.dp

/** The gap between two blocks, and the smallest block drawn, so a jingle still shows. */
private val BlockGap = 2.dp
private val MinBlockHeight = 6.dp

/** A long queue scrolls rather than shrinking a four-minute track below twenty dp. */
private const val MIN_DP_PER_MINUTE = 5f
private const val MINUTE_MS = 60_000f
