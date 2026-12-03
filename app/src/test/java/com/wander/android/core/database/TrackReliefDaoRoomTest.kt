package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.database.entity.TrackReliefEntity
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The tracks' shapes as [com.wander.android.core.database.dao.TrackReliefDao] keeps and finds them. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class TrackReliefDaoRoomTest {
    private lateinit var db: WanderDatabase
    private val reliefs get() = db.trackReliefDao()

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
    fun aShapeIsReadBackOnlyForTheMeasureItWasTakenWith() = runBlocking {
        val shape = TrackReliefEntity("navidrome:1", byteArrayOf(0, 64, -1), coveredMs = 180_000, version = 1)
        reliefs.put(shape)

        assertEquals(shape, reliefs.observe("navidrome:1", version = 1).first())
        assertNull(reliefs.observe("navidrome:1", version = 2).first())
        assertNull(reliefs.observe("navidrome:2", version = 1).first())
    }

    @Test
    fun unshapedListsMusicWithoutAShapeOfTheCurrentMeasure() = runBlocking {
        db.trackDao().insertNewTracks(
            listOf(
                track("1"),
                track("2", isLive = true),
                track("3", isEpisode = true),
                track("4"),
                track("5")
            )
        )
        reliefs.put(TrackReliefEntity("navidrome:4", byteArrayOf(1), coveredMs = 1_000, version = 1))
        reliefs.put(TrackReliefEntity("navidrome:5", byteArrayOf(1), coveredMs = 1_000, version = 0))

        assertEquals(setOf("navidrome:1", "navidrome:5"), reliefs.unshaped(version = 1).toSet())
    }

    /** The migration must build exactly the table Room expects, or upgraded installs fail to open. */
    @Test
    fun theMigrationBuildsTheTableRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = columns(sqlite)
        sqlite.execSQL("DROP TABLE track_reliefs")
        MIGRATION_50_51.migrate(sqlite)
        assertEquals(expected, columns(sqlite))
    }

    /** Name, type, NOT NULL and primary-key position of each column, as SQLite reports them. */
    private fun columns(sqlite: SupportSQLiteDatabase): List<String> =
        sqlite.query("PRAGMA table_info(`track_reliefs`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }

    private fun track(id: String, isLive: Boolean = false, isEpisode: Boolean = false) = TrackEntity(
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
        addedTimestamp = id.toLong(),
        isLive = isLive,
        isEpisode = isEpisode
    )
}
