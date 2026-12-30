package com.wander.android.data.sources.navidrome.home

import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * A server on a real socket, so that what is tested is what OkHttp puts on the wire: which address
 * was asked, with what, and what a connection cut half-way does. [songBytes] answers `stream`.
 */
internal class FakeMusicServer(path: String = "") : Closeable {
    enum class Mood { WELL, DROPS_CONNECTION, BAD_GATEWAY, REDIRECTS, NOT_A_MUSIC_SERVER }

    private val socket = ServerSocket(0, BACKLOG, InetAddress.getByName("127.0.0.1"))
    val url: HttpUrl = "http://127.0.0.1:${socket.localPort}$path".toHttpUrl()

    /** Every request line and its headers, in the order they came. */
    val asked = CopyOnWriteArrayList<List<String>>()
    val lines get() = asked.map { it.first() }

    @Volatile
    var mood = Mood.WELL
    val songBytes = ByteArray(SONG_BYTES) { it.toByte() }

    init {
        thread(isDaemon = true) {
            try {
                while (true) socket.accept().let { thread(isDaemon = true) { serve(it) } }
            } catch (_: SocketException) {
                // Closed by the test.
            }
        }
    }

    private fun serve(client: Socket) = client.use {
        val reader = it.getInputStream().bufferedReader()
        val request = generateSequence { reader.readLine() }.takeWhile(String::isNotEmpty).toList()
        if (request.isEmpty()) return@use
        asked += request
        if (mood == Mood.DROPS_CONNECTION) return@use
        it.getOutputStream().write(answer(request))
    }

    private fun answer(request: List<String>): ByteArray {
        val from = request.firstOrNull { it.startsWith("Range:") }?.substringAfter("bytes=")?.substringBefore("-")
        return when {
            mood == Mood.BAD_GATEWAY -> reply("502 Bad Gateway", "down".toByteArray())
            mood == Mood.REDIRECTS -> reply("302 Found", ByteArray(0), "Location: /elsewhere")
            mood == Mood.NOT_A_MUSIC_SERVER -> reply("200 OK", "<html>Printer</html>".toByteArray())
            "/stream.view" !in request.first() -> reply("200 OK", OK.toByteArray())
            from == null -> reply("200 OK", songBytes)
            else -> reply("206 Partial Content", songBytes.drop(from.toInt()).toByteArray())
        }
    }

    private fun reply(status: String, body: ByteArray, vararg headers: String): ByteArray =
        (listOf("HTTP/1.1 $status", "Content-Length: ${body.size}", "Connection: close") + headers)
            .joinToString("\r\n", postfix = "\r\n\r\n").toByteArray() + body

    override fun close() = socket.close()

    private companion object {
        const val BACKLOG = 16
        const val SONG_BYTES = 100
        const val OK = """{"subsonic-response":{"status":"ok","version":"1.16.1"}}"""
    }
}
