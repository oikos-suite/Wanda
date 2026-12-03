package com.wander.android.ui.screens.player.relief

import com.wander.android.data.model.Refrain

/** What each bar of the relief draws, worked out once per track and bar count, not per frame. */
internal object ReliefBars {

    /**
     * How tall each of [count] equal stretches of a [durationMs] track draws, 0 to 1: the mean of
     * the [levels] measured over that stretch, spread evenly over the first [coveredMs]. A stretch
     * past what was measured (a decode that stopped short of the end) is 0, drawn flat, rather than
     * a height made up for it.
     */
    fun heights(levels: List<Float>, coveredMs: Long, durationMs: Long, count: Int): FloatArray {
        val heights = FloatArray(count)
        if (levels.isEmpty() || coveredMs <= 0L || durationMs <= 0L) return heights
        // In whole numbers: bar edges that fall exactly on a slice edge must not pick up the next.
        val slices = levels.size.toLong()
        val per = count * coveredMs
        for (bar in 0 until count) {
            val first = (bar * durationMs * slices / per).coerceAtMost(slices).toInt()
            val end = ((bar + 1) * durationMs * slices + per - 1).div(per).coerceAtMost(slices).toInt()
            if (first < end) heights[bar] = levels.subList(first, end).average().toFloat()
        }
        return heights
    }

    /**
     * [heights] spread over the whole bar, this track's quietest to its loudest. Mastered music moves
     * only a few decibels between a verse and a chorus, which on the measure's 30 dB scale is a row
     * of nearly equal bars near the top: it is the track's own range that shows its shape. The
     * quietest tenth of the bars sits at [FLOOR] and the loudest reaches the top. A bar at 0 (not
     * measured, or silent) stays 0, and a track with no range at all draws every bar in full.
     */
    fun spread(heights: FloatArray): FloatArray {
        val sounding = heights.filter { it > 0f }.sorted()
        if (sounding.isEmpty()) return heights
        val low = sounding[(sounding.size * QUIET_SHARE).toInt()]
        val range = sounding.last() - low
        return FloatArray(heights.size) { bar ->
            val height = heights[bar]
            when {
                height <= 0f -> 0f
                range <= 0f -> 1f
                else -> FLOOR + (1f - FLOOR) * ((height - low) / range).coerceAtLeast(0f)
            }
        }
    }

    /** Whether the middle of each of [count] stretches of the track is sung as a refrain. */
    fun inRefrain(refrains: List<Refrain>, durationMs: Long, count: Int): BooleanArray =
        BooleanArray(count) { bar ->
            val middleMs = (bar + 0.5) * durationMs / count
            refrains.any { middleMs >= it.startMs && middleMs < it.endMs }
        }

    /** Which refrain [ms] is in, or -1 outside them all. */
    fun refrainAt(refrains: List<Refrain>, ms: Long): Int = refrains.indexOfFirst { ms >= it.startMs && ms < it.endMs }

    /** The share of a track's bars drawn at [FLOOR], so a fade in or out does not set the scale. */
    private const val QUIET_SHARE = 0.1f

    /** The quietest a sounding bar draws, as a share of the full height. */
    private const val FLOOR = 0.15f
}
