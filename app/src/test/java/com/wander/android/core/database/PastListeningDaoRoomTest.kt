package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What was playing around a moment in the past, as Home's pull back in time reads it. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class PastListeningDaoRoomTest {
    private lateinit var db: WanderDatabase
    private val history get() = db.historyDao()

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WanderDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun close() = db.close()

    @Test
    fun eachTrackOnceInTheOrderFirstHeardWithHowOftenItPlayed() = runBlocking {
        insert(track("1"), track("2"))
        play("2", SINCE + 10)
        play("1", SINCE + 20)
        play("2", SINCE + 30)

        val plays = playedBetween()
        assertEquals(listOf("Track 2", "Track 1"), plays.map { it.track.title })
        assertEquals(listOf(2, 1), plays.map { it.timesPlayed })
        assertEquals(SINCE + 10, plays.first().firstPlayedAt)
    }

    @Test
    fun onlyPlaysInsideTheWindowCountWithItsEndLeftOut() = runBlocking {
        insert(track("1"), track("2"), track("3"))
        play("1", SINCE - 1)
        play("2", SINCE)
        play("3", UNTIL)

        assertEquals(listOf("Track 2"), playedBetween().map { it.track.title })
    }

    @Test
    fun hiddenPlaysAndLiveStreamsAreLeftOut() = runBlocking {
        insert(track("1"), track("2", isLive = true), track("3"))
        history.hidePlay(play("1", SINCE + 1))
        play("2", SINCE + 2)
        play("3", SINCE + 3)

        assertEquals(listOf("Track 3"), playedBetween().map { it.track.title })
    }

    private fun playedBetween() = runBlocking { db.pastListeningDao().playedBetween(SINCE, UNTIL, limit = 10) }

    private fun play(id: String, at: Long) = runBlocking {
        history.recordHistory(HistoryEntity(trackId = "navidrome:$id", playedAt = at))
    }

    private fun insert(vararg tracks: TrackEntity) = runBlocking { db.trackDao().insertNewTracks(tracks.toList()) }

    private fun track(id: String, isLive: Boolean = false) = TrackEntity(
        id = "navidrome:$id",
        sourceTrackId = id,
        source = SourceType.NAVIDROME,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        albumId = "navidrome:Album",
        artistId = null,
        durationMs = 1_000,
        artworkUrl = null,
        streamUri = null,
        trackNumber = null,
        discNumber = null,
        year = null,
        genre = null,
        bitRateKbps = null,
        format = null,
        isLive = isLive,
        isEpisode = false
    )

    private companion object {
        const val SINCE = 1_000_000L
        const val UNTIL = SINCE + 3 * 60 * 60 * 1_000L
    }
}
