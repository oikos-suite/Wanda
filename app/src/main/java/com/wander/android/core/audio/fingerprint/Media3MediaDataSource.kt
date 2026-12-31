package com.wander.android.core.audio.fingerprint

import android.media.MediaDataSource
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.IOException

/**
 * A stream read through Media3 [DataSource]s the way `MediaExtractor` asks: by absolute position.
 *
 * Before the first sample comes out, every container parser of the platform has a look: at the
 * start, past the cover in the tag, at the last bytes, and back to the start for the next parser.
 * Each jump used to close the stream and open another, and closing an unfinished HTTP response
 * reads on for up to a tenth of a second in the hope of keeping the connection. Measured on an
 * emulator, that was 5 requests for a plain MP3 and 59 for a WebM, which had the server send 127 MB
 * for a song of 3.6. So what was read is kept, in [BLOCK_BYTES] pieces, for the next look at it; a
 * short jump forward reads through; and a long one is made on a second stream while the first waits
 * where it was, to be read on from once the parsers are done.
 *
 * `MediaExtractor` calls this from its own threads, hence the locks. It reports a failed read only
 * as a failed decode, so [readFailed] keeps the difference between "the audio never came" and "the
 * audio came and could not be decoded" for whoever asks why.
 */
@OptIn(UnstableApi::class)
internal class Media3MediaDataSource(
    private val sources: DataSource.Factory,
    private val spec: DataSpec
) : MediaDataSource() {

    /** An open stream and the block it reads next. */
    private class Stream(val source: DataSource, var next: Long)

    /** Least recently read first. */
    private val streams = ArrayDeque<Stream>()

    /** The blocks read last, by index; only the last of a source is shorter than [BLOCK_BYTES]. */
    private val blocks = object : LinkedHashMap<Long, ByteArray>(KEPT_BLOCKS, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: Map.Entry<Long, ByteArray>) = size > KEPT_BLOCKS
    }

    private var length = C.LENGTH_UNSET.toLong()

    /** Whether opening or reading the source threw: the network, the cache or the server failed. */
    @Volatile
    var readFailed = false
        private set

    @Synchronized
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int = reading {
        var total = 0
        while (total < size && !isPastEnd(position + total)) {
            val at = position + total
            val block = block(at / BLOCK_BYTES)
            val from = (at % BLOCK_BYTES).toInt()
            val count = minOf(size - total, block.size - from)
            if (count <= 0) break
            block.copyInto(buffer, offset + total, from, from + count)
            total += count
        }
        if (total == 0 && size > 0) END else total
    }

    @Synchronized
    override fun getSize(): Long = reading {
        if (length == C.LENGTH_UNSET.toLong()) block(0)
        length
    }

    @Synchronized
    override fun close() {
        while (streams.isNotEmpty()) streams.removeFirst().source.close()
        blocks.clear()
    }

    private fun isPastEnd(at: Long) = length != C.LENGTH_UNSET.toLong() && at >= length

    private inline fun <T> reading(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        readFailed = true
        throw e
    }

    /** Block [index]: kept from before, or read from the stream that is nearest to it. */
    private fun block(index: Long): ByteArray {
        blocks[index]?.let { return it }
        val stream = streamFor(index)
        var read = readNext(stream)
        while (stream.next <= index && read.size == BLOCK_BYTES) read = readNext(stream)
        // Short of [index] only when the source ended before it, and then there is nothing there.
        return if (stream.next > index) read else NOTHING
    }

    /** A stream that reaches [index] by reading on a little, or a new one opened there. */
    private fun streamFor(index: Long): Stream {
        val near = streams.filter { index - it.next in 0..READ_THROUGH_BLOCKS }.maxByOrNull { it.next }
        if (near != null) {
            streams.remove(near)
        } else if (streams.size == MAX_STREAMS) {
            streams.removeFirst().source.close()
        }
        return (near ?: open(index)).also(streams::addLast)
    }

    private fun open(index: Long): Stream {
        val at = index * BLOCK_BYTES
        val source = sources.createDataSource()
        var opened = false
        try {
            val remaining = source.open(spec.subrange(at))
            opened = true
            if (remaining != C.LENGTH_UNSET.toLong()) length = at + remaining
        } finally {
            if (!opened) source.close()
        }
        return Stream(source, index)
    }

    /**
     * Reads and keeps the next block of [stream]. A stream that has given its last byte is closed
     * at once, which costs nothing; so is one that failed, for the next read to open another.
     */
    private fun readNext(stream: Stream): ByteArray {
        val bytes = ByteArray(BLOCK_BYTES)
        var filled = 0
        var ended = true
        try {
            while (filled < BLOCK_BYTES) {
                val read = stream.source.read(bytes, filled, BLOCK_BYTES - filled)
                if (read == C.RESULT_END_OF_INPUT) break
                filled += read
            }
            ended = filled < BLOCK_BYTES || isPastEnd((stream.next + 1) * BLOCK_BYTES)
        } finally {
            if (ended) {
                streams.remove(stream)
                stream.source.close()
            }
        }
        if (filled < BLOCK_BYTES) length = stream.next * BLOCK_BYTES + filled
        val block = if (filled == BLOCK_BYTES) bytes else bytes.copyOf(filled)
        blocks[stream.next++] = block
        return block
    }

    private companion object {
        /** What `MediaDataSource.readAt` returns at the end of the source. */
        const val END = -1

        /** The most `MediaExtractor` asks for at once. */
        const val BLOCK_BYTES = 64 * 1024

        /** A megabyte: the start, a tag with a cover and the end, all at once. */
        const val KEPT_BLOCKS = 16

        /** 256 KB, the jump under which Media3's own MP4 parser reads through as well. */
        const val READ_THROUGH_BLOCKS = 4L

        /** The one being read, and the one left waiting where the audio is. */
        const val MAX_STREAMS = 2

        const val LOAD_FACTOR = 0.75f

        val NOTHING = ByteArray(0)
    }
}
