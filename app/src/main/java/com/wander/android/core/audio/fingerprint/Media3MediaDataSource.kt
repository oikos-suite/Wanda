package com.wander.android.core.audio.fingerprint

import android.media.MediaDataSource
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.IOException

/**
 * A Media3 [DataSource] read the way `MediaExtractor` asks: by absolute position.
 *
 * Containers are mostly read front to back, so the open stream is kept and read on while the
 * positions follow on; a jump (an MP4 index at the end of the file, a seek) reopens the source at
 * the new offset, which over HTTP is a range request and in the cache a different span.
 *
 * `MediaExtractor` calls this from its own threads, hence the lock. It reports a failed read only as
 * a failed decode, so [readFailed] keeps the difference between "the audio never came" and "the
 * audio came and could not be decoded" for whoever asks why.
 */
@OptIn(UnstableApi::class)
internal class Media3MediaDataSource(
    private val source: DataSource,
    private val spec: DataSpec
) : MediaDataSource() {

    private var opened = false
    private var position = 0L
    private var length = C.LENGTH_UNSET.toLong()

    /** Whether opening or reading the source threw: the network, the cache or the server failed. */
    @Volatile
    var readFailed = false
        private set

    @Synchronized
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int = reading {
        val pastEnd = length != C.LENGTH_UNSET.toLong() && position >= length
        var total = 0
        if (size > 0 && !pastEnd) {
            if (!opened || position != this.position) reopenAt(position)
            total = fill(buffer, offset, size)
        }
        when {
            size == 0 -> 0
            total == 0 -> END
            else -> total
        }
    }

    /** Reads until [size] bytes are in [buffer] or the source ends; returns how many it read. */
    private fun fill(buffer: ByteArray, offset: Int, size: Int): Int {
        var total = 0
        while (total < size) {
            val read = source.read(buffer, offset + total, size - total)
            if (read == C.RESULT_END_OF_INPUT) break
            total += read
            position += read
        }
        return total
    }

    @Synchronized
    override fun getSize(): Long = reading {
        if (!opened) reopenAt(0)
        length
    }

    private inline fun <T> reading(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        readFailed = true
        throw e
    }

    @Synchronized
    override fun close() {
        if (opened) source.close()
        opened = false
    }

    private fun reopenAt(at: Long) {
        if (opened) source.close()
        opened = false
        val remaining = source.open(spec.subrange(at))
        opened = true
        position = at
        if (length == C.LENGTH_UNSET.toLong() && remaining != C.LENGTH_UNSET.toLong()) {
            length = at + remaining
        }
    }

    private companion object {
        /** What `MediaDataSource.readAt` returns at the end of the source. */
        const val END = -1
    }
}
