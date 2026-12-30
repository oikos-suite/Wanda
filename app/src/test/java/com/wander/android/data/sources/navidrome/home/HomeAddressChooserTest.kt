package com.wander.android.data.sources.navidrome.home

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeAddressChooserTest {
    private val confirmed = HomeAddress(
        main = "https://music.example.com".toHttpUrl(),
        home = "http://192.168.1.5:4533".toHttpUrl(),
        network = AtHome.identity
    )
    private val stored = MutableStateFlow<HomeAddress?>(confirmed)
    private val networks = FakeLocalNetworks(AtHome)
    private val song = "https://music.example.com/rest/stream.view?id=1".toHttpUrl()
    private var probes = 0
    private var answers: suspend () -> Boolean = { true }

    private fun TestScope.chooser() = HomeAddressChooser(
        stored = stored,
        networks = networks,
        probe = {
            probes++
            answers()
        },
        scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        // A phone that has been on for a while.
        clock = { currentTime + 1_000_000 }
    )

    @Test
    fun atHomeAndAnsweringIsInUse() = runTest {
        val chooser = chooser()

        assertEquals(HomeStatus.IN_USE, chooser.state.value.status)
        assertEquals("http://192.168.1.5:4533/rest/stream.view?id=1", chooser.route(song)?.url.toString())
        assertNull(chooser.route("https://www.youtube.com/rest/stream.view".toHttpUrl()))
        assertTrue(chooser.mayAnswer)
    }

    @Test
    fun anotherNetworkWithTheSameAddressesIsNotEvenProbed() = runTest {
        networks.move(AtACafe)
        val chooser = chooser()

        assertEquals(HomeStatus.AWAY, chooser.state.value.status)
        assertNull(chooser.route(song))
        assertEquals(0, probes)
    }

    @Test
    fun mobileDataIsNeverProbedAndComingHomeIs() = runTest {
        networks.move(null)
        val chooser = chooser()
        assertEquals(HomeStatus.AWAY, chooser.state.value.status)
        assertEquals(0, probes)

        networks.move(AtHome)
        assertEquals(HomeStatus.IN_USE, chooser.state.value.status)
        assertEquals(1, probes)

        networks.move(null)
        assertNull(chooser.route(song))
        assertEquals(1, probes)
    }

    @Test
    fun withoutAConfirmedAddressTheNetworkIsNotWatched() = runTest {
        stored.value = null
        val chooser = chooser()
        assertEquals(HomeStatus.NOT_SET, chooser.state.value.status)

        stored.value = confirmed.copy(network = null)
        assertEquals(HomeStatus.UNCONFIRMED, chooser.state.value.status)
        assertNull(chooser.route(song))
        assertEquals(0, networks.watchers)
        assertEquals(0, probes)

        stored.value = confirmed
        assertEquals(HomeStatus.IN_USE, chooser.state.value.status)
    }

    @Test
    fun aRequestWaitsForTheFirstCheckButNotForever() = runTest {
        val answer = CompletableDeferred<Boolean>()
        answers = { answer.await() }
        val chooser = chooser()
        val early = async { chooser.route(song) }
        advanceTimeBy(100)
        answer.complete(true)
        assertNotNull(early.await())

        answers = { CompletableDeferred<Boolean>().await() }
        networks.move(null)
        networks.move(AtHome.copy(handle = 9))
        val before = currentTime
        assertNull(chooser.route(song))
        assertTrue(currentTime - before <= 2_000)
    }

    @Test
    fun aFailureLeavesHomeAtOnceAndOneCheckBringsItBack() = runTest {
        val chooser = chooser()
        val route = chooser.route(song)!!
        advanceTimeBy(60_000)
        answers = { false }

        chooser.reportFailure(route)

        assertEquals(HomeStatus.SILENT, chooser.state.value.status)
        assertFalse(chooser.mayAnswer)
        assertEquals(2, probes)

        // Requests keep coming; the server is asked again only once half a minute has passed.
        answers = { true }
        repeat(20) { assertNull(chooser.route(song)) }
        assertEquals(2, probes)
        advanceTimeBy(30_001)
        assertNull(chooser.route(song))
        assertEquals(3, probes)
        assertNotNull(chooser.route(song))
    }

    @Test
    fun nothingIsCheckedWhileNothingIsAsked() = runTest {
        answers = { false }
        val chooser = chooser()
        advanceTimeBy(24 * 60 * 60_000L)

        assertEquals(HomeStatus.SILENT, chooser.state.value.status)
        assertEquals(1, probes)
    }

    @Test
    fun aFailureFromANetworkAlreadyLeftChangesNothing() = runTest {
        val chooser = chooser()
        val old = chooser.route(song)!!
        networks.move(AtHome.copy(handle = 5))

        chooser.reportFailure(old)

        assertEquals(HomeStatus.IN_USE, chooser.state.value.status)
    }
}
