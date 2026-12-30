package com.wander.android.data.repository

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.database.foldRow
import com.wander.android.data.sources.scrobble.LastFmServer
import com.wander.android.data.sources.scrobble.ListenBrainzClient
import com.wander.android.data.sources.scrobble.RefusedCredential
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Last.fm turning the API key down stops the sending, and loses none of what was played. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LastFmKeyRefusedTest {
    private val server = LastFmServer()
    private val db = foldDatabase()
    private val dao get() = db.historyDao()

    private fun forwarding() =
        ScrobbleForwarding(dao, server.storage, ListenBrainzClient(server.http), server.client)

    private fun play(at: Long) = runBlocking { dao.recordHistory(HistoryEntity(trackId = TRACK, playedAt = at)) }
    private fun owed() = runBlocking { dao.getPendingLastFm(limit = 50).map { it.historyId } }

    @Before
    fun addTrack() = runBlocking {
        db.trackDao().upsertTracks(listOf(foldRow(TRACK, "Around the World")))
    }

    @After
    fun close() = db.close()

    @Test
    fun playsWaitForAKeyThatWorksAndThenGo() = runBlocking {
        val before = play(at = 1_000_000)
        server.refuse(INVALID_KEY)
        assertFalse(forwarding().forward())

        // After a restart it is still known to be the key, and what is played meanwhile waits too.
        val restarted = forwarding()
        assertEquals(mapOf(ScrobbleService.LASTFM to RefusedCredential.API_KEY), restarted.signedOut.value)
        val since = play(at = 2_000_000)
        assertEquals(listOf(before, since), owed())

        server.answer = """{"session":{"name":"bjork","key":"new-session"}}"""
        restarted.finishLastFm("token").getOrThrow()
        assertEquals(listOf(before, since), owed())
        assertEquals(emptyMap<ScrobbleService, RefusedCredential>(), restarted.signedOut.value)

        server.answer = """{"scrobbles":{}}"""
        restarted.forward()
        assertEquals("new-session", server.calls.last()["sk"])
        assertTrue("both plays in one call", "track[1]" in server.calls.last())
        assertEquals(emptyList<Long>(), owed())
    }

    private companion object {
        const val TRACK = "local:t1"
        const val INVALID_KEY = 10
    }
}
