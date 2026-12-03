package com.wander.android.data.repository

import com.wander.android.data.repository.SonicNeighbours.Companion.dot

/** The arithmetic of a bridge radio: library tracks laid along the line between two sounds. */
internal object BridgePath {

    /** One stop: a candidate's id and how far along the bridge it sounds, 0 to 1. */
    data class Stop(val trackId: String, val along: Float)

    /**
     * The candidates laid along the straight line between two sounds, [from] and [to] (unit vectors).
     *
     * [stops] points are spaced evenly between the two ends, and each takes the candidate nearest
     * it that no earlier point took, so the radio moves from one sound to the other a step at a
     * time and never plays a track twice. Fewer stops when there are fewer candidates.
     *
     * How far along a stop sounds is its projection onto the line, so a track that sits nearer
     * the first end than its slot says shows that, rather than echoing its slot number.
     */
    fun between(from: FloatArray, to: FloatArray, candidates: Map<String, FloatArray>, stops: Int): List<Stop> {
        val span = FloatArray(from.size) { to[it] - from[it] }
        val spanSquared = dot(span, span)
        val left = candidates.toMutableMap()
        return (1..stops).mapNotNull { step ->
            val t = step.toFloat() / (stops + 1)
            val point = FloatArray(from.size) { (1 - t) * from[it] + t * to[it] }
            left.entries.maxByOrNull { dot(point, it.value) }?.let { (id, vector) ->
                left.remove(id)
                Stop(id, along(vector, from, span, spanSquared))
            }
        }
    }

    private fun along(vector: FloatArray, from: FloatArray, span: FloatArray, spanSquared: Float): Float {
        if (spanSquared == 0f) return 0f
        var sum = 0f
        for (i in vector.indices) sum += (vector[i] - from[i]) * span[i]
        return (sum / spanSquared).coerceIn(0f, 1f)
    }
}
