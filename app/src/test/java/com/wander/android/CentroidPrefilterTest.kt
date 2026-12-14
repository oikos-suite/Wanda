package com.wander.android

import com.wander.android.core.audio.fingerprint.AudioEmbedder
import com.wander.android.data.repository.EmbeddingScorer
import com.wander.android.data.repository.RecordingSimilarity
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The centroid check the duplicate pass runs before opening a candidate must never turn away a
 * track the exact mean test would have accepted: it is there to save reading, not to decide.
 */
class CentroidPrefilterTest {

    private val threshold = 0.75f

    @Test
    fun `no candidate the exact mean test accepts is dropped by its centroid`() {
        val random = Random(7)
        var accepted = 0
        repeat(400) {
            val base = unit(random)
            val a = track(random, base, segments = 120 + random.nextInt(600), noise = random.nextFloat())
            val b = track(random, base, segments = 120 + random.nextInt(600), noise = random.nextFloat())
            val meanA = RecordingSimilarity.mean(unpacked(a))
            val exact = RecordingSimilarity.dot(meanA, RecordingSimilarity.mean(unpacked(b)))
            if (exact >= threshold) {
                accepted++
                assertTrue(
                    "exact $exact passed but the centroid refused it",
                    RecordingSimilarity.mayMatch(meanA, centroidOf(b), threshold)
                )
            }
        }
        assertTrue("the test must exercise accepted pairs", accepted > 50)
    }

    @Test
    fun `a row with no centroid yet is always opened`() {
        assertTrue(RecordingSimilarity.mayMatch(unit(Random(1)), null, threshold))
    }

    private fun centroidOf(packed: ByteArray): ByteArray =
        AudioEmbedder.pack(EmbeddingScorer.summaryOf(AudioEmbedder.flatten(AudioEmbedder.unpack(packed))))

    private fun unpacked(packed: ByteArray) = AudioEmbedder.unpack(packed)

    /** A track: segments scattered around [base], drifting over time, quantised as stored. */
    private fun track(random: Random, base: FloatArray, segments: Int, noise: Float): ByteArray {
        val drift = unit(random)
        val rows = Array(segments) { s ->
            val t = s.toFloat() / segments
            normalise(
                FloatArray(base.size) { d ->
                    base[d] + 0.6f * t * drift[d] + noise * (random.nextFloat() - 0.5f)
                }
            )
        }
        return AudioEmbedder.pack(rows)
    }

    private fun unit(random: Random) = normalise(FloatArray(AudioEmbedder.EMBED_DIM) { random.nextFloat() - 0.5f })

    private fun normalise(v: FloatArray): FloatArray {
        var n = 0f
        for (x in v) n += x * x
        n = sqrt(n)
        return FloatArray(v.size) { v[it] / n }
    }
}
