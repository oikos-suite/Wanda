package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.dao.DayCover
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The play log read by calendar, in the phone's own days, without what was taken out of History. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class HistoryCalendarDaoRoomTest {
    private lateinit var db: WanderDatabase
    private val day = LocalDate.of(2026, 12, 12)

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WanderDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun close() = db.close()

    private fun at(day: LocalDate, hour: Int) =
        day.atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private suspend fun play(track: String, at: Long, hidden: Boolean = false) =
        db.historyDao().recordHistory(HistoryEntity(trackId = track, playedAt = at, hidden = hidden))

    private suspend fun addTracks() = db.trackDao().insertNewTracks(
        listOf("a" to "one", "b" to "one", "c" to "two").map { (id, cover) ->
            TrackEntity.fromUnifiedTrack(
                UnifiedTrack(id = id, source = SourceType.LOCAL, title = id, artist = "B", artworkUrl = cover)
            )
        }
    )

    @Test
    fun daysAddUpByCoverAndLeaveOutWhatWasRemoved() = runBlocking {
        addTracks()
        play("a", at(day, 0))
        play("b", at(day, 23))
        play("c", at(day, 12))
        play("c", at(day, 13), hidden = true)
        play("a", at(day.plusDays(1), 0))

        val covers = db.historyCalendarDao().dayCovers(at(day, 0), at(day.plusDays(2), 0)).first()

        assertEquals(
            setOf(DayCover(346, "one", 2), DayCover(346, "two", 1), DayCover(347, "one", 1)),
            covers.toSet()
        )
    }

    @Test
    fun theMostPlayedComesFirst() = runBlocking {
        addTracks()
        play("a", at(day, 9))
        repeat(3) { play("c", at(day, 10 + it)) }

        val most = db.historyCalendarDao().mostPlayed(at(day, 0), at(day.plusDays(1), 0), limit = 5).first()

        assertEquals(listOf("c" to 3, "a" to 1), most.map { it.track.id to it.plays })
    }

    @Test
    fun steppingBackSkipsDaysWithNothingLeft() = runBlocking {
        addTracks()
        play("a", at(day.minusDays(5), 9))
        play("a", at(day.minusDays(1), 9), hidden = true)
        play("a", at(day, 9))

        val dao = db.historyCalendarDao()
        assertEquals(at(day.minusDays(5), 9), dao.lastPlayBefore(at(day, 0)).first())
        assertEquals(at(day.minusDays(5), 9), dao.firstPlayAt().first())
        assertEquals(1, dao.playsBetween(at(day, 0), at(day.plusDays(1), 0)).first().size)
    }
}
