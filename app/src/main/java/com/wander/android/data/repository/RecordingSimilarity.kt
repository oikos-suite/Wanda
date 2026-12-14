package com.wander.android.data.repository

import com.wander.android.core.audio.fingerprint.AudioEmbedder
import kotlin.math.sqrt

/**
 * The arithmetic of "are these two the same recording", apart from where the vectors come from.
 */
internal object RecordingSimilarity {

    /**
     * How far below the real threshold a stored centroid may score and still be opened.
     *
     * A centroid is the mean of a track's minute-long chunk means, not of its segments, so it
     * points very slightly away from the true mean when the last chunk is short. The slack keeps
     * that from ever turning a real duplicate away; the exact mean test still runs on what passes.
     */
    const val CENTROID_SLACK = 0.10f

    /** Whether a track with this stored [centroid] could pass the mean test against [mean]. */
    fun mayMatch(mean: FloatArray, centroid: ByteArray?, threshold: Float): Boolean {
        val summary = centroid?.let(AudioEmbedder::unpack) ?: return true
        if (summary.isEmpty()) return true
        return dot(mean, mean(summary)) >= threshold - CENTROID_SLACK
    }

    /**
     * Computes symmetric sequence similarity between two embedding sequences.
     * Score is the average of best cosine matches in both directions.
     */
    fun sequence(a: Array<FloatArray>, b: Array<FloatArray>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        return (meanBest(a, b) + meanBest(b, a)) / 2f
    }

    private fun meanBest(from: Array<FloatArray>, to: Array<FloatArray>): Float {
        var sum = 0f
        for (v in from) {
            var best = -1f
            for (w in to) {
                val d = dot(v, w)
                if (d > best) best = d
            }
            sum += best
        }
        return sum / from.size
    }

    /** The normalised mean of [vectors]. */
    fun mean(vectors: Array<FloatArray>): FloatArray {
        val dim = vectors[0].size
        val mean = FloatArray(dim)
        for (v in vectors) {
            for (i in 0 until dim) mean[i] += v[i]
        }
        var normSq = 0f
        for (i in 0 until dim) {
            mean[i] /= vectors.size
            normSq += mean[i] * mean[i]
        }
        val norm = sqrt(normSq)
        if (norm > 0f) {
            for (i in 0 until dim) mean[i] /= norm
        }
        return mean
    }

    fun dot(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (i in a.indices) s += a[i] * b[i]
        return s
    }
}
