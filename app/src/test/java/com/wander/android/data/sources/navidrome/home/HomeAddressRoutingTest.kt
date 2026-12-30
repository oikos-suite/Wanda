package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.navidrome.SubsonicCredentials
import com.wander.android.data.sources.navidrome.SubsonicRequestSigner
import com.wander.android.data.sources.navidrome.home.FakeMusicServer.Mood
import com.wander.android.di.NetworkModule
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import okhttp3.Response
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app's own artwork client, over real sockets: signing, the swap, and falling back. */
class HomeAddressRoutingTest {
    private val main = FakeMusicServer("/navidrome")
    private val home = FakeMusicServer()
    private val networks = FakeLocalNetworks(AtHome)
    private val scope = CoroutineScope(Dispatchers.Default)
    private val storage = SecureStorage(FakeSharedPreferences()).apply {
        setNavidromeCredentials(main.url.toString(), "alice", "secret")
        homeAddress.set(home.url, AtHome.identity)
    }
    private val chooser =
        HomeAddressChooser(storage.homeAddress.address, networks, SubsonicHomeProbe(), scope, System::currentTimeMillis)
    private val client = NetworkModule.provideArtworkHttpClient(
        SubsonicRequestSigner(SubsonicCredentials().apply { configure(main.url.toString(), "alice", "secret") }),
        HomeAddressRouting(chooser, networks)
    )

    @After
    fun close() {
        scope.cancel()
        main.close()
        home.close()
    }

    private fun get(endpoint: String, range: String? = null): Response {
        val request = Request.Builder().url("${main.url}/rest/$endpoint")
        range?.let { request.header("Range", it) }
        return client.newCall(request.build()).execute()
    }

    /** What the home server was asked, without the first check. */
    private val askedAtHome get() = home.lines.filter { "/ping.view" !in it }

    @Test
    fun theCheckSaysNothingAboutWhoIsAsking() = runBlocking {
        chooser.confirm()

        val check = home.asked.single()
        assertEquals("GET /rest/ping.view?v=1.16.1&c=Wanda&f=json HTTP/1.1", check.first())
        assertTrue(check.none { "alice" in it || it.startsWith("Authorization") || it.startsWith("Cookie") })
    }

    @Test
    fun aSignedRequestGoesHomeOnceAndIsReportedAtTheMainAddress() {
        val response = get("getCoverArt.view?id=al-1").apply { close() }

        val line = askedAtHome.single()
        assertTrue(line, line.startsWith("GET /rest/getCoverArt.view?id=al-1&u=alice&t="))
        assertTrue(main.asked.isEmpty())
        // Media3 stores where a stream was "redirected" to, and this one would carry a token.
        val reported = response.request.url.toString()
        assertEquals("${main.url}/rest/getCoverArt.view?id=al-1", reported.substringBefore("&u="))
    }

    @Test
    fun aServerThatVanishedIsReplacedByTheMainOneEvenForAWrite() {
        runBlocking { chooser.confirm() }
        home.close()

        get("star.view?id=1").close()

        assertEquals(1, main.asked.size)
        assertEquals(HomeStatus.SILENT, chooser.state.value.status)
    }

    @Test
    fun aReadCutHalfWayIsAskedAgainAtTheMainAddress() {
        runBlocking { chooser.confirm() }
        home.mood = Mood.DROPS_CONNECTION

        assertArrayEquals(main.songBytes, get("stream.view?id=1").body.bytes())

        assertEquals(1, main.asked.size)
    }

    @Test
    fun aWriteCutHalfWayIsNotSentTwice() {
        runBlocking { chooser.confirm() }
        home.mood = Mood.DROPS_CONNECTION

        listOf("star.view?id=1", "scrobble.view?id=1", "createPlaylist.view?name=a", "somethingNew.view").forEach {
            networks.move(null)
            networks.move(AtHome)
            home.mood = Mood.WELL
            runBlocking { chooser.confirm() }
            home.mood = Mood.DROPS_CONNECTION
            home.asked.clear()
            assertThrows(it, IOException::class.java) { get(it).close() }
            assertEquals(it, 1, askedAtHome.size)
        }

        assertTrue(main.asked.isEmpty())
    }

    @Test
    fun aProxyWithNothingBehindItFallsBackForAReadOnly() {
        runBlocking { chooser.confirm() }
        home.mood = Mood.BAD_GATEWAY
        assertEquals(200, get("getSong.view?id=1").use { it.code })
        assertEquals(1, main.asked.size)
    }

    @Test
    fun aWriteRefusedByAProxyIsNotRepeated() {
        runBlocking { chooser.confirm() }
        home.mood = Mood.BAD_GATEWAY
        assertEquals(502, get("star.view?id=1").use { it.code })
        assertTrue(main.asked.isEmpty())
    }

    /** The song is opened at home, the phone leaves, and the player asks for the rest of it. */
    @Test
    fun aSongGoesOnFromTheSameByteAtTheOtherAddress() {
        val start = get("stream.view?id=1").body.bytes().take(40)
        networks.move(null)
        val rest = get("stream.view?id=1", range = "bytes=40-").body.bytes()

        assertArrayEquals(home.songBytes, start.toByteArray() + rest)
        assertEquals(1, askedAtHome.size)
        assertTrue(main.asked.single().any { it == "Range: bytes=40-" })
    }

    /** Android has moved to another network and has not said so yet. */
    @Test
    fun nothingIsSentOnANetworkThatIsNotTheRecognisedOne() {
        runBlocking { chooser.confirm() }
        networks.actual = AtACafe

        get("getSong.view?id=1").close()
        get("star.view?id=1").close()

        assertTrue(askedAtHome.toString(), askedAtHome.isEmpty())
        assertEquals(2, main.asked.size)
    }

    @Test
    fun somethingElseAtThatAddressGetsNoRequest() {
        listOf(Mood.NOT_A_MUSIC_SERVER, Mood.REDIRECTS).forEach { mood ->
            home.mood = mood
            networks.move(null)
            networks.move(AtHome)
            get("getSong.view?id=1").close()
        }
        assertTrue(home.lines.all { "/ping.view" in it && "alice" !in it })
        assertEquals(2, main.asked.size)
    }

    @Test
    fun signingOutForgetsTheHomeAddress() {
        storage.clearNavidromeCredentials()

        assertNull(storage.homeAddress.address.value)
        assertTrue(storage.exportAll().keys.none { "home" in it && "navidrome" in it })
        get("getSong.view?id=1").close()
        assertTrue(askedAtHome.isEmpty())
    }
}
