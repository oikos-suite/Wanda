package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.HttpClientFactory
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.navidrome.SubsonicApiClient
import com.wander.android.data.sources.navidrome.SubsonicCredentials
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeAddressSettingsTest {
    private val home = "http://192.168.1.5:4533".toHttpUrl()
    private val networks = FakeLocalNetworks(AtHome)
    private var answers = true
    private var ping = """{"status":"ok"}"""
    private var pings = 0
    private val scope = CoroutineScope(Dispatchers.Default)
    private val storage = SecureStorage(FakeSharedPreferences()).apply {
        setNavidromeCredentials("https://music.example.com/", "alice", "secret")
    }
    private val probe = HomeProbe { answers }
    private val chooser =
        HomeAddressChooser(storage.homeAddress.address, networks, probe, scope, System::currentTimeMillis)
    private val api = SubsonicApiClient(
        HttpClient(
            MockEngine {
                pings++
                respond(
                    """{"subsonic-response":$ping}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        ) { install(ContentNegotiation) { json(HttpClientFactory.jsonConfig) } },
        SubsonicCredentials().apply { configure("https://music.example.com", "alice", "secret") }
    )
    private val settings = HomeAddressSettings(storage, networks, probe, chooser, api)

    @After
    fun close() = scope.cancel()

    @Test
    fun anAddressThatAnswersIsTiedToThisNetworkAndUsed() = runBlocking {
        assertEquals(HomeSaved.IN_USE, settings.save(home))

        assertEquals(AtHome.identity, storage.homeAddress.address.value?.network)
        assertEquals(HomeStatus.IN_USE, settings.state.value.status)
    }

    @Test
    fun oneThatDoesNotAnswerIsKeptButTiedToNoNetwork() = runBlocking {
        answers = false
        assertEquals(HomeSaved.NOT_ANSWERING, settings.save(home))

        assertEquals(home, storage.homeAddress.address.value?.home)
        assertNull(storage.homeAddress.address.value?.network)
        assertEquals(0, pings)
    }

    @Test
    fun savingTheSameAddressAgainAwayFromHomeKeepsItsNetwork() = runBlocking {
        settings.save(home)
        networks.move(null)

        assertEquals(HomeSaved.NOT_ANSWERING, settings.save(home))
        assertEquals(AtHome.identity, storage.homeAddress.address.value?.network)

        settings.save("http://192.168.1.6:4533".toHttpUrl())
        assertNull(storage.homeAddress.address.value?.network)
    }

    @Test
    fun aServerThatWasSilentIsBackAsSoonAsItIsSavedAgain() = runBlocking {
        settings.save(home)
        val route = chooser.route("https://music.example.com/rest/ping.view".toHttpUrl())!!
        chooser.reportFailure(route)

        assertEquals(HomeSaved.IN_USE, settings.save(home))
    }

    @Test
    fun aServerThatRefusesTheAccountIsNotUsed() = runBlocking {
        ping = """{"status":"failed","error":{"code":40,"message":"Wrong username or password"}}"""

        assertEquals(HomeSaved.ACCOUNT_REFUSED, settings.save(home))
        assertNull(storage.homeAddress.address.value?.network)
    }

    @Test
    fun removingItLeavesTheAccountAlone() = runBlocking {
        settings.save(home)
        settings.remove()

        assertNull(storage.homeAddress.address.value)
        assertTrue(storage.navidromeConfigured.value)
    }

    @Test
    fun signingInToAnotherServerDropsItAndToTheSameOneDoesNot() = runBlocking {
        settings.save(home)
        storage.setNavidromeCredentials("https://music.example.com", "alice", "new password")
        assertEquals(home, storage.homeAddress.address.value?.home)

        storage.setNavidromeCredentials("https://other.example.com", "alice", "secret")
        assertNull(storage.homeAddress.address.value)
    }

    /** The address says where somebody lives on their network: it is an account key, like the main one. */
    @Test
    fun itTravelsOnlyWithTheAccountsInABackupAndComesBackWhole() = runBlocking {
        settings.save(home)
        val exported = storage.exportAll().filterValues { it != null }.mapValues { it.value!! }
        val keys = exported.keys.filter { "navidrome_home" in it }
        assertEquals(2, keys.size)
        assertTrue(keys.all(storage::isAccountKey))

        val restored = SecureStorage(FakeSharedPreferences()).apply { importAll(exported) { true } }
        assertEquals(storage.homeAddress.address.value, restored.homeAddress.address.value)
    }
}
