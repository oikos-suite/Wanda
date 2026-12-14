package com.wander.android.data.soundmap

import androidx.compose.runtime.Immutable
import com.wander.android.core.database.dao.SoundMapRow
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * One track on the sound map.
 *
 * [x] runs from the slowest of the library (0) to the fastest (1) and [y] from the calmest (0) to
 * the most energetic (1). [hue] is its key's place on the circle of fifths, in degrees, so keys a
 * fifth apart get neighbouring colours; [tonal] is how clear that key is, 0 for none.
 */
@Immutable
data class SoundMapPoint(
    val trackId: String,
    val x: Float,
    val y: Float,
    val hue: Float,
    val tonal: Float
)

/**
 * Where each track goes, and which tracks are near a spot. Pure, so it is tested without a screen.
 *
 * The axes are ranks, not raw values: a library is mostly mid-tempo, and raw tempo would pile it in
 * a column down the middle of the card with the edges empty. By rank the songs fill the card
 * evenly, and "faster" still means faster than the songs to its left.
 */
internal object SoundMapLayout {

    fun place(rows: List<SoundMapRow>): List<SoundMapPoint> {
        val xs = ranks(rows.map { it.tempo })
        val ys = ranks(rows.map { it.energy })
        return rows.mapIndexed { i, row ->
            val angle = Math.toDegrees(atan2(row.keyY, row.keyX).toDouble()).toFloat()
            SoundMapPoint(
                trackId = row.trackId,
                x = xs[i],
                y = ys[i],
                hue = (angle + FULL_TURN) % FULL_TURN,
                tonal = hypot(row.keyX, row.keyY).coerceIn(0f, 1f)
            )
        }
    }

    /** Each value's rank as a fraction from 0 to 1; equal values share the mean of their ranks. */
    fun ranks(values: List<Float>): FloatArray {
        val result = FloatArray(values.size)
        if (values.size < 2) return result.also { it.fill(HALF) }
        val order = values.indices.sortedBy { values[it] }
        var start = 0
        while (start < order.size) {
            var end = start
            while (end + 1 < order.size && values[order[end + 1]] == values[order[start]]) end++
            val rank = (start + end) / 2f / (order.size - 1)
            for (k in start..end) result[order[k]] = rank
            start = end + 1
        }
        return result
    }

    /**
     * The index of the point closest to ([x], [y]), both in the map's 0..1 units, measured on a
     * card [aspect] times as tall as it is wide; -1 when there are none.
     */
    fun nearest(points: List<SoundMapPoint>, x: Float, y: Float, aspect: Float): Int =
        points.indices.minByOrNull { distance(points[it], x, y, aspect) } ?: -1

    /** The ids of the [count] points closest to [center], [center] itself first: its corner of the map. */
    fun around(points: List<SoundMapPoint>, center: Int, count: Int): List<String> {
        val from = points.getOrNull(center) ?: return emptyList()
        val others = points.filter { it.trackId != from.trackId }.sortedBy { distance(it, from.x, from.y, 1f) }
        return listOf(from.trackId) + others.take(count - 1).map { it.trackId }
    }

    private fun distance(point: SoundMapPoint, x: Float, y: Float, aspect: Float): Float {
        val dx = point.x - x
        val dy = (point.y - y) * aspect
        return dx * dx + dy * dy
    }

    private const val HALF = 0.5f
    private const val FULL_TURN = 360f
}
