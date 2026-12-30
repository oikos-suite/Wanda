package com.wander.android.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The migration must build exactly the table Room expects, and keep the lyrics already there. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class WordTimingMigrationTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        db = foldDatabase()
    }

    @After
    fun close() = db.close()

    @Test
    fun lyricsKeptBeforeWordTimingAreStillThereAndYetToBeAskedAbout() = runBlocking {
        val sqlite = db.openHelper.writableDatabase
        val expected = columns(sqlite)
        sqlite.execSQL("DROP TABLE track_lyrics")
        // As version 56 created it, from its exported schema.
        sqlite.execSQL(
            "CREATE TABLE `track_lyrics` (`trackId` TEXT NOT NULL, `plainLyrics` TEXT NOT NULL, " +
                "`syncedLyrics` TEXT, `source` TEXT NOT NULL, `syncedAt` INTEGER NOT NULL, `absentSince` INTEGER, " +
                "`viaCatalog` INTEGER NOT NULL, PRIMARY KEY(`trackId`))"
        )
        sqlite.execSQL(
            "INSERT INTO track_lyrics VALUES ('navidrome:1', 'One', '[00:01.000]One', 'Subsonic', 5, NULL, 0)"
        )

        MIGRATION_56_57.migrate(sqlite)

        assertEquals(expected, columns(sqlite))
        val kept = db.trackLyricsDao().getLyricsForTrack("navidrome:1")!!
        assertEquals("[00:01.000]One", kept.syncedLyrics)
        assertNull(kept.timedLines)
        assertFalse(kept.wordsAsked)
    }

    /** Each column's name, type, NOT NULL and key position, as SQLite reports them. */
    private fun columns(sqlite: SupportSQLiteDatabase): List<String> =
        sqlite.query("PRAGMA table_info(`track_lyrics`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }
}
