package com.wander.android.ui.screens.settings

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.sync.ScrobbleForwardScheduler
import com.wander.android.data.repository.ScrobbleForwarding
import com.wander.android.data.sources.scrobble.LastFmServer
import com.wander.android.data.sources.scrobble.ListenBrainzClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A Last.fm key or secret with a typing mistake in it can be typed again. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LastFmKeyAgainTest {
    private val server = LastFmServer()
    private val db = foldDatabase()
    private val opened = mutableListOf<String>()
    private lateinit var viewModel: ScrobblingViewModel

    @Before
    fun signedOut() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.storage.clearAllCredentials()
        viewModel = ScrobblingViewModel(
            ScrobbleForwarding(db.historyDao(), server.storage, ListenBrainzClient(server.http), server.client),
            ScrobbleForwardScheduler(RuntimeEnvironment.getApplication()),
            server.storage
        )
    }

    @After
    fun close() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun settled() = runBlocking { viewModel.busy.first { !it } }

    @Test
    fun aRefusedKeyIsAskedForAgainAndTheNextOneIsUsed() {
        viewModel.startLastFm(opened::add)
        assertEquals(LastFmStep.NeedsKey, viewModel.lastFmStep.value)

        server.refuse(INVALID_KEY)
        viewModel.saveLastFmKey("mistyped", "secret", opened::add)
        settled()
        assertEquals(LastFmStep.NeedsKey, viewModel.lastFmStep.value)
        assertNotNull(viewModel.error.value)

        // Closed and come back to: the key that was kept is tried, refused and asked for again.
        viewModel.cancelLastFm()
        viewModel.startLastFm(opened::add)
        settled()
        assertEquals(LastFmStep.NeedsKey, viewModel.lastFmStep.value)
        assertTrue(opened.isEmpty())

        server.answer = """{"token":"abc"}"""
        viewModel.saveLastFmKey("right", "secret", opened::add)
        settled()
        assertEquals("right", server.calls.last()["api_key"])
        assertTrue(viewModel.lastFmStep.value is LastFmStep.Approving)
        assertNull(viewModel.error.value)
        assertEquals(1, opened.size)
    }

    @Test
    fun aRefusedSecretIsAskedForAgainOnceApproved() {
        server.answer = """{"token":"abc"}"""
        viewModel.saveLastFmKey("key", "mistyped", opened::add)
        settled()

        server.refuse(BAD_SIGNATURE)
        viewModel.finishLastFm()
        settled()
        assertEquals(LastFmStep.NeedsKey, viewModel.lastFmStep.value)
    }

    @Test
    fun notYetApprovedKeepsTheKey() {
        server.answer = """{"token":"abc"}"""
        viewModel.saveLastFmKey("key", "secret", opened::add)
        settled()

        server.refuse(NOT_APPROVED)
        viewModel.finishLastFm()
        settled()
        assertTrue(viewModel.lastFmStep.value is LastFmStep.Approving)
        assertNotNull(viewModel.error.value)
    }

    private companion object {
        const val INVALID_KEY = 10
        const val BAD_SIGNATURE = 13
        const val NOT_APPROVED = 14
    }
}
