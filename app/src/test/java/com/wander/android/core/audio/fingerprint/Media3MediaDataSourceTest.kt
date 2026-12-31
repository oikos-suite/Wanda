package com.wander.android.core.audio.fingerprint

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.wander.android.core.database.KeystoreRobolectricRunner
import java.io.IOException
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** `MediaExtractor` jumps about before it reads; the stream behind it must not start over each time. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class Media3MediaDataSourceTest {
    private val song = Random(1).nextBytes(3_000_000)
    private val server = Server(song)

    @Test
    fun theParsersJumpsOpenOneStreamForTheAudioAndOneForTheEnd() {
        val source = source()
        assertEquals(song.size.toLong(), source.size)
        repeat(5) {
            source.expect(0, 2_048)
            source.expect(200_000, 4_096)
            source.expect(song.size - 128L, 128)
        }
        for (at in 200_000L until song.size step 30_000) source.expect(at, 30_000)

        assertEquals(2, server.opens)
        assertTrue("sent ${server.sent}", server.sent <= song.size + 2 * BLOCK)
        assertEquals(0, server.abandoned)
    }

    @Test
    fun aFarJumpIsNotReadThrough() {
        val source = source()
        source.expect(0, 1_000)
        source.expect(2_000_000, 1_000)
        assertEquals(2, server.opens)
        assertTrue("sent ${server.sent}", server.sent <= 2 * BLOCK)
        source.close()
        assertEquals("both streams are closed", 0, server.open)
    }

    @Test
    fun anyReadGivesTheBytesThatAreThere() {
        val source = source()
        val random = Random(2)
        repeat(300) { source.expect(random.nextLong(song.size.toLong()), 1 + random.nextInt(150_000)) }
        assertEquals(-1, source.readAt(song.size.toLong(), ByteArray(10), 0, 10))
        assertEquals(0, source.readAt(0, ByteArray(10), 0, 0))
        assertFalse(source.readFailed)
    }

    @Test
    fun aStreamThatDoesNotSayItsLengthIsReadToItsEnd() {
        server.saysLength = false
        val source = source()
        assertEquals(-1, source.size)
        for (at in 0L until song.size step 65_000) source.expect(at, 65_000)
        assertEquals(-1, source.readAt(song.size.toLong(), ByteArray(10), 0, 10))
        assertEquals(1, server.opens)
    }

    @Test
    fun aFailedReadIsReportedAndTheNextOneOpensAnotherStream() {
        val source = source()
        source.expect(0, 1_000)
        server.broken = true
        assertThrows(IOException::class.java) { source.readAt(100_000, ByteArray(10), 0, 10) }
        assertTrue(source.readFailed)
        server.broken = false
        source.expect(100_000, 1_000)
    }

    private fun source() = Media3MediaDataSource(server, DataSpec(Uri.parse("https://music.example/1")))

    private fun Media3MediaDataSource.expect(at: Long, size: Int) {
        val expected = song.copyOfRange(at.toInt(), minOf(song.size, at.toInt() + size))
        val buffer = ByteArray(size + 3)
        assertEquals(expected.size, readAt(at, buffer, 3, size))
        assertArrayEquals(expected, buffer.copyOfRange(3, 3 + expected.size))
    }

    /** Serves [bytes], and counts what it is asked for. */
    private class Server(private val bytes: ByteArray) : DataSource.Factory {
        var opens = 0
        var open = 0
        var sent = 0L

        /** Streams closed with more than a block still to come. */
        var abandoned = 0
        var saysLength = true
        var broken = false

        override fun createDataSource(): DataSource = object : BaseDataSource(true) {
            private var at = 0
            private var opened = false

            override fun open(dataSpec: DataSpec): Long {
                at = dataSpec.position.toInt()
                opened = true
                opens++
                open++
                return if (saysLength) (bytes.size - at).toLong() else C.LENGTH_UNSET.toLong()
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (broken) throw IOException("broken")
                if (at == bytes.size) return C.RESULT_END_OF_INPUT
                val count = minOf(length, bytes.size - at, 8_192)
                bytes.copyInto(buffer, offset, at, at + count)
                at += count
                sent += count
                return count
            }

            override fun getUri(): Uri? = null

            override fun close() {
                if (!opened) return
                opened = false
                open--
                if (bytes.size - at > BLOCK) abandoned++
            }
        }
    }

    private companion object {
        const val BLOCK = 64 * 1024
    }
}
