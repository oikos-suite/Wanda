package com.wander.android.ui.screens.queue

import androidx.compose.runtime.Immutable
import com.wander.android.core.playback.SleepTimerState
import kotlin.math.abs

/** One block of the queue's timeline: an entry, when it starts and how long it lasts, from now. */
@Immutable
internal data class TimelineSpan(val entry: QueueEntry, val startMs: Long, val lengthMs: Long) {
    val endMs: Long get() = startMs + lengthMs
}

/**
 * What is left of the playing entry, then every upcoming entry, back to back from now.
 *
 * Null when any of them has no known length. A block drawn at a guessed size would put every block
 * after it, and the time the queue ends, in the wrong place, so the timeline says it cannot be drawn
 * instead.
 */
internal fun timelineSpans(
    current: QueueEntry?,
    currentDurationMs: Long,
    positionMs: Long,
    upcoming: List<QueueEntry>
): List<TimelineSpan>? {
    val untimed = (current != null && currentDurationMs <= 0L) || upcoming.any { it.track.durationMs <= 0L }
    if (untimed) return null
    val spans = ArrayList<TimelineSpan>(upcoming.size + 1)
    var at = 0L
    current?.let { playing ->
        val left = (currentDurationMs - positionMs).coerceAtLeast(0L)
        spans += TimelineSpan(playing, 0L, left)
        at = left
    }
    upcoming.forEach { entry ->
        spans += TimelineSpan(entry, at, entry.track.durationMs)
        at += entry.track.durationMs
    }
    return spans
}

/**
 * How many spans a stop line dropped at [atMs] keeps playing: the count whose last end lies nearest
 * to it. Never fewer than one — the line cannot fall before the end of the track playing now.
 */
internal fun keptCount(spans: List<TimelineSpan>, atMs: Long): Int =
    (1..spans.size).minBy { abs(spans[it - 1].endMs - atMs) }

/**
 * How many spans play before the sleep timer stops playback: up to and including the entry an
 * "after this track" timer names, or all of them for any other timer — a countdown is not a point
 * on the queue, and the timeline only draws the line it owns.
 */
internal fun keptBy(spans: List<TimelineSpan>, timer: SleepTimerState): Int {
    if (timer !is SleepTimerState.AfterTrack) return spans.size
    val index = spans.indexOfFirst { it.entry.track.id == timer.trackId }
    return if (index < 0) spans.size else index + 1
}

/**
 * The spacing of the clock marks down the side of a timeline [totalMs] long: every ten minutes for an
 * evening, every half hour or hour for a queue that runs into the night.
 */
internal fun tickStepMs(totalMs: Long): Long = when {
    totalMs <= EVENING_MS -> TEN_MINUTES_MS
    totalMs <= NIGHT_MS -> HALF_HOUR_MS
    else -> HOUR_MS
}

/**
 * Offsets from now, within [totalMs], at which the local clock reads a multiple of [stepMs].
 * [zoneOffsetMs] is the local zone's offset from UTC at [nowWallMs], so the marks land on 21:00 and
 * 21:10 where the listener lives, not on round numbers of UTC.
 */
internal fun clockTicks(nowWallMs: Long, zoneOffsetMs: Long, totalMs: Long, stepMs: Long): List<Long> {
    val local = nowWallMs + zoneOffsetMs
    var offset = (local / stepMs + 1) * stepMs - local
    val ticks = ArrayList<Long>()
    while (offset <= totalMs) {
        ticks += offset
        offset += stepMs
    }
    return ticks
}

private const val TEN_MINUTES_MS = 600_000L
private const val HALF_HOUR_MS = 1_800_000L
private const val HOUR_MS = 3_600_000L

/** Up to two hours, marks every ten minutes; up to six, every half hour; beyond, every hour. */
private const val EVENING_MS = 2 * HOUR_MS
private const val NIGHT_MS = 6 * HOUR_MS
