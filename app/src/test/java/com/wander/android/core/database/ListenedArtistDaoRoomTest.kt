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

/** Who has been listened to lately, as Home's artist rail reads it from the history. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class ListenedArtistDaoRoomTest {
    private lateinit var db: WanderDatabase
    private val history get() = db.historyDao()
    private val listening get() = db.listenedArtistDao()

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
    fun thisWeeksListeningOutweighsMorePlaysLongAgo() = runBlocking {
        insert(track("1", "Recent"), track("2", "Old"))
        play("1", NOW)
        repeat(2) { play("2", NOW - 60 * DAY) }

        assertEquals(listOf("Recent", "Old"), credits().map { it.artist })
    }

    @Test
    fun aPlayWeighsLessTheOlderItIs() = runBlocking {
        insert(track("1", "Artist"))
        play("1", NOW)
        play("1", NOW - HALF_LIFE)

        assertEquals(1.5, credits().single().weight, 1e-9)
    }

    @Test
    fun oneCreditWhateverItsCaseSpeltAsLastHeard() = runBlocking {
        insert(track("1", "the band", artistId = "a1"), track("2", "The Band", artistId = "a2"))
        play("1", NOW - DAY)
        play("2", NOW)

        val credit = credits().single()
        assertEquals("The Band", credit.artist)
        assertEquals("a2", credit.artistId)
        assertEquals(NOW, credit.lastPlayed)
    }

    @Test
    fun hiddenOldEpisodeAndLivePlaysDoNotCount() = runBlocking {
        insert(
            track("1", "Hidden"),
            track("2", "Before"),
            track("3", "Show", isEpisode = true),
            track("4", "Radio", isLive = true),
            track("5", "Heard")
        )
        history.hidePlay(play("1", NOW))
        play("2", SINCE - 1)
        play("3", NOW)
        play("4", NOW)
        play("5", NOW)

        assertEquals(listOf("Heard"), credits().map { it.artist })
    }

    private fun credits() = runBlocking { listening.listenedCredits(SINCE, NOW, HALF_LIFE, limit = 10) }

    private fun play(id: String, at: Long) = runBlocking {
        history.recordHistory(HistoryEntity(trackId = "navidrome:$id", playedAt = at))
    }

    private fun insert(vararg tracks: TrackEntity) = runBlocking { db.trackDao().insertNewTracks(tracks.toList()) }

    private fun track(
        id: String,
        artist: String,
        artistId: String? = null,
        isEpisode: Boolean = false,
        isLive: Boolean = false
    ) = TrackEntity(
        id = "navidrome:$id",
        sourceTrackId = id,
        source = SourceType.NAVIDROME,
        title = "Track $id",
        artist = artist,
        album = "Album",
        albumId = "navidrome:Album",
        artistId = artistId,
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
        isEpisode = isEpisode
    )

    private companion object {
        const val DAY = 24L * 60 * 60 * 1_000
        const val NOW = 1_000L * DAY
        const val SINCE = NOW - 90 * DAY
        const val HALF_LIFE = 14 * DAY
    }
}
