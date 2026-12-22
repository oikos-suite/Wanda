package com.wander.android.ui.screens.player.lens

import androidx.compose.runtime.Immutable
import com.wander.android.data.model.Refrain
import com.wander.android.data.model.TrackRelief
import com.wander.android.ui.screens.player.relief.ReliefBars
import kotlin.math.abs
import kotlin.math.sign

/**
 * What stands along the lens, evenly spread over the track: how tall each mark is, whether it is in
 * a refrain, and its [ranks], how many marks lie between two as important. The lens shows a mark only
 * where it has the room, so the closer it looks, the finer the marks that come up between the others.
 */
@Immutable
internal class LensMarks(val heights: FloatArray, val ranks: IntArray, val inRefrain: BooleanArray) {
    val count: Int get() = heights.size

    companion object {
        /** The track's loudness, measured in fewer places than there are marks and joined up between them. */
        fun ofShape(relief: TrackRelief, refrains: List<Refrain>, durationMs: Long): LensMarks {
            val steps = ReliefBars.spread(
                ReliefBars.heights(relief.levels, relief.coveredMs, durationMs, relief.levels.size)
            )
            val heights = FloatArray(SHAPE_MARKS) { mark ->
                val at = mark / (SHAPE_MARKS - 1f) * steps.lastIndex
                val from = at.toInt().coerceAtMost(steps.lastIndex)
                val to = (from + 1).coerceAtMost(steps.lastIndex)
                steps[from] + (steps[to] - steps[from]) * (at - from)
            }
            val ranks = IntArray(SHAPE_MARKS) { if (it == 0) SHAPE_MARKS - 1 else it.takeLowestOneBit() }
            return LensMarks(heights, ranks, ReliefBars.inRefrain(refrains, durationMs, SHAPE_MARKS))
        }

        /** The track as a ruler of time, for one whose loudness isn't known: seconds, tens, minutes. */
        fun ofTime(refrains: List<Refrain>, durationMs: Long): LensMarks {
            val step = RULER_STEPS.first { durationMs / (it * MS_PER_SECOND) < MOST_MARKS || it == RULER_STEPS.last() }
            val count = (durationMs / (step * MS_PER_SECOND)).toInt() + 1
            val spans = RULER_SPANS.filter { it >= step }
            val span = IntArray(count) { mark -> spans.last { mark * step % it == 0 } }
            return LensMarks(
                heights = FloatArray(count) { RULER_HEIGHTS.getValue(span[it]) },
                ranks = IntArray(count) { span[it] / step },
                inRefrain = ReliefBars.inRefrain(refrains, durationMs, count)
            )
        }

        /** One more than a power of two, so that halving the marks always leaves the first and the last. */
        private const val SHAPE_MARKS = 1025
        private const val MS_PER_SECOND = 1_000L
        private const val MOST_MARKS = 1_800
        private val RULER_STEPS = listOf(1, 5, 10)
        private val RULER_HEIGHTS = mapOf(1 to 0.16f, 5 to 0.26f, 10 to 0.4f, 30 to 0.55f, 60 to 0.8f, 600 to 1f)
        private val RULER_SPANS = RULER_HEIGHTS.keys.toList()
    }
}

/**
 * Where [at] is seen through a lens held at [focus], both 0 to 1 along the track: spread apart around
 * the focus, [power] times as wide there as at rest, and drawn together towards the ends, which stay put.
 */
internal fun throughLens(at: Float, focus: Float, power: Float): Float {
    val side = if (at > focus) 1f - focus else focus
    if (side <= 0f) return at
    val away = abs(at - focus) / side
    return focus + (at - focus).sign * side * (power + 1f) * away / (power * away + 1f)
}

/** How much finer the finger moves the playhead, raised [lift] above where it came down: 1 to 8 times. */
internal fun finenessAt(lift: Float, unit: Float): Float =
    (1f + (lift / unit - LEVEL_GIVE).coerceAtLeast(0f)).coerceAtMost(FINEST)

/** A finger along the bar wanders this far, in units, before it counts as raised. */
private const val LEVEL_GIVE = 0.7f
internal const val FINEST = 8f
