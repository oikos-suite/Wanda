package com.wander.android.data.sources.navidrome

import com.wander.android.core.network.HttpClientFactory
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsSyncType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which lyrics call a server gets, by the versions of `songLyrics` it declares. */
class LyricsRequestTest {
    private val asked = mutableListOf<Url>()

    @Test
    fun `a server with version 2 is asked for enhanced lyrics`() = runBlocking {
        val lyrics = server("""{"name":"songLyrics","versions":[1,2]}""")
        assertTrue(lyrics.timesWords())
        assertEquals(LyricsSyncType.WORD_SYNCED, lyrics.song().syncType)
        assertEquals("true", lyricsRequest().parameters["enhanced"])
    }

    @Test
    fun `a server with version 1 is asked as before and its first entry taken`() = runBlocking {
        val lyrics = server("""{"name":"songLyrics","versions":[1]},{"name":"transcoding","versions":[1,2]}""")
        assertFalse(lyrics.timesWords())
        assertEquals(listOf("Eyes"), lyrics.song().lines.map { it.text })
        assertNull(lyricsRequest().parameters["enhanced"])
    }

    @Test
    fun `a server without the extension keeps the classic call`() = runBlocking {
        val lyrics = server("""{"name":"formPost","versions":[1]}""")
        assertFalse(lyrics.timesWords())
        assertEquals("Classic", lyrics.song().plainLyrics)
        assertTrue(asked.none { "getLyricsBySongId" in it.encodedPath })
    }

    @Test
    fun `the extensions are asked for once, and again after a failure`() = runBlocking {
        val lyrics = server("""{"name":"songLyrics","versions":[1,2]}""", failures = 1)
        assertFalse(lyrics.timesWords())
        repeat(3) { assertTrue(lyrics.timesWords()) }
        assertEquals(2, asked.size)
    }

    private suspend fun NavidromeLyrics.song(): LyricsData = fetch("navidrome:7", "7").getOrThrow()!!

    private fun lyricsRequest() = asked.single { "getLyricsBySongId" in it.encodedPath }

    private fun server(extensions: String, failures: Int = 0): NavidromeLyrics {
        val engine = MockEngine { request ->
            asked += request.url
            if (asked.size <= failures) throw IOException("down")
            val answer = when (request.url.encodedPath.substringAfterLast('/')) {
                "getOpenSubsonicExtensions.view" -> """"openSubsonicExtensions":[$extensions]"""
                "getLyricsBySongId.view" -> LYRICS
                "getSong.view" -> """"song":{"id":"7","title":"T","artist":"A"}"""
                else -> """"lyrics":{"value":"Classic"}"""
            }
            respond(
                """{"subsonic-response":{"status":"ok","version":"1.16.1",$answer}}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val credentials = SubsonicCredentials().apply { configure("https://music.example", "user", "pass") }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(HttpClientFactory.jsonConfig) } }
        return NavidromeLyrics(SubsonicApiClient(client, credentials))
    }

    private companion object {
        const val LYRICS = """"lyricsList":{"structuredLyrics":[
            {"kind":"translation","lang":"eng","synced":true,"line":[{"start":0,"value":"Eyes"}]},
            {"kind":"main","lang":"ko","synced":true,"line":[{"start":0,"value":"눈"}],"cueLine":[
                {"index":0,"value":"눈","cue":[{"start":0,"end":300,"value":"눈","byteStart":0,"byteEnd":2}]}]}]}"""
    }
}
