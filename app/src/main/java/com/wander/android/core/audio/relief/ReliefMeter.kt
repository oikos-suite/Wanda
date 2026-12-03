package com.wander.android.core.audio.relief

import kotlin.math.log10
import kotlin.math.sqrt

/**
 * A track's loudness along its length, from decoded mono samples: the root mean square of each of
 * [SLICES] equal slices, in decibels below the loudest slice, mapped onto a byte.
 *
 * Decibels rather than raw amplitude because that is how loudness is heard: on a linear scale a
 * verse at half the chorus's amplitude would draw half as tall, though it sounds only a little
 * quieter, and every quiet intro would flatten into the floor. [RANGE_DB] below the peak is the
 * floor; anything quieter draws as nothing.
 */
internal object ReliefMeter {

    /** How many slices a track is cut into: more than a bar on screen ever shows. */
    const val SLICES = 100

    /** How the levels are measured, stored with them; changing the measure means bumping this. */
    const val VERSION = 1

    private const val RANGE_DB = 30f
    private const val MAX_LEVEL = 255f

    /** One level per slice of [samples], or null when there is too little audio or only silence. */
    fun levels(samples: FloatArray): ByteArray? {
        if (samples.size < SLICES) return null
        val rms = FloatArray(SLICES) { slice ->
            val from = (slice.toLong() * samples.size / SLICES).toInt()
            val to = ((slice + 1L) * samples.size / SLICES).toInt()
            var sum = 0.0
            for (i in from until to) sum += samples[i] * samples[i]
            sqrt(sum / (to - from)).toFloat()
        }
        val peak = rms.max()
        return if (peak <= 0f) {
            null
        } else {
            ByteArray(SLICES) { slice -> byteOf(rms[slice], peak) }
        }
    }

    private fun byteOf(rms: Float, peak: Float): Byte {
        val db = if (rms <= 0f) -RANGE_DB else 20f * log10(rms / peak)
        val level = (1f + db.coerceIn(-RANGE_DB, 0f) / RANGE_DB) * MAX_LEVEL
        return level.toInt().toByte()
    }
}
