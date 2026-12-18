package com.wander.android.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import com.wander.android.core.database.entity.TrackFoldEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** `track_folds` itself: the migration, the writes, and what `LibraryFold` reads back. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class TrackFoldRoomTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        db = foldDatabase()
    }

    @After
    fun close() = db.close()

    private val folds get() = db.trackFoldDao()

    /** The migration must build exactly the table Room expects, or upgraded installs fail to open. */
    @Test
    fun theMigrationBuildsTheTableRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = schema(sqlite)
        sqlite.execSQL("DROP TABLE track_folds")
        MIGRATION_54_55.migrate(sqlite)
        assertEquals(expected, schema(sqlite))
    }

    @Test
    fun theMigrationRunsTwiceWithoutFailing() {
        val sqlite = db.openHelper.writableDatabase
        MIGRATION_54_55.migrate(sqlite)
        MIGRATION_54_55.migrate(sqlite)
    }

    @Test
    fun theMigrationIsRegistered() {
        assertTrue(WANDER_MIGRATIONS.any { it.startVersion == 54 && it.endVersion == 55 })
    }

    @Test
    fun replaceAllReplacesEveryFold() = runBlocking {
        folds.replaceAll(listOf(TrackFoldEntity("a", "k"), TrackFoldEntity("b", "k")))
        folds.replaceAll(listOf(TrackFoldEntity("c", "j")))
        assertEquals(listOf(TrackFoldEntity("c", "j")), folds.getAllOnce())
    }

    @Test
    fun replaceAllWithNothingClearsTheTable() = runBlocking {
        folds.replaceAll(listOf(TrackFoldEntity("a", "k")))
        folds.replaceAll(emptyList())
        assertTrue(folds.getAllOnce().isEmpty())
    }

    @Test
    fun foldMatesAreFoundFromEitherSide() = runBlocking {
        folds.replaceAll(listOf(TrackFoldEntity("a", "k"), TrackFoldEntity("b", "k"), TrackFoldEntity("x", "y")))
        assertEquals(setOf("a", "b"), folds.foldMatesOf("k").toSet())
        assertEquals(setOf("a", "b", "k"), folds.foldMatesOf("a").toSet())
        assertTrue(folds.foldMatesOf("lonely").isEmpty())
    }

    @Test
    fun candidatesAreTheUsersSongsOnly() = runBlocking {
        db.trackDao().insertNewTracks(
            listOf(
                foldRow("navidrome:1", "In the library"),
                foldRow("ytm:2", "Liked", library = false, liked = true),
                foldRow("ytm:3", "Downloaded", library = false, downloaded = true),
                foldRow("ytm:4", "Seen in a search", library = false),
                foldRow("podcast:5", "An episode", episode = true)
            )
        )
        assertEquals(setOf("navidrome:1", "ytm:2", "ytm:3"), folds.candidates().map { it.id }.toSet())
    }

    @Test
    fun theStampMovesWithWhatAFoldDependsOn() = runBlocking {
        val tracks = db.trackDao()
        tracks.insertNewTracks(listOf(foldRow("navidrome:1", "One More Time")))
        val start = folds.observeStamp().first()

        tracks.insertNewTracks(listOf(foldRow("ytm:2", "One More Time (Lyrics)")))
        val added = folds.observeStamp().first()
        tracks.setLiked("ytm:2", true)
        val liked = folds.observeStamp().first()
        db.recordingSplitDao().upsert(
            listOf(com.wander.android.core.database.entity.RecordingSplitEntity("navidrome:1", "ytm:2", 0))
        )
        val pinned = folds.observeStamp().first()

        assertEquals(4, setOf(start, added, liked, pinned).size)
    }

    @Test
    fun theStampIgnoresRowsThatAreNotTheUsers() = runBlocking {
        val tracks = db.trackDao()
        tracks.insertNewTracks(listOf(foldRow("navidrome:1", "One More Time")))
        val start = folds.observeStamp().first()
        tracks.insertNewTracks(listOf(foldRow("ytm:9", "A search hit", library = false)))
        assertEquals(start, folds.observeStamp().first())
    }

    private fun schema(sqlite: SupportSQLiteDatabase): List<String> {
        val columns = sqlite.query("PRAGMA table_info(`track_folds`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }
        val indices = sqlite.query("PRAGMA index_list(`track_folds`)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }
        return columns + indices.sorted()
    }
}
