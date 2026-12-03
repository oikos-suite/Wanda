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

    /** Whether the middle of each of [count] stretches of the track is sung as a refrain. */
    fun inRefrain(refrains: List<Refrain>, durationMs: Long, count: Int): BooleanArray =
        BooleanArray(count) { bar ->
            val middleMs = (bar + 0.5) * durationMs / count
            refrains.any { middleMs >= it.startMs && middleMs < it.endMs }
        }

    /** Which refrain [ms] is in, or -1 outside them all. */
    fun refrainAt(refrains: List<Refrain>, ms: Long): Int = refrains.indexOfFirst { ms >= it.startMs && ms < it.endMs }
}
