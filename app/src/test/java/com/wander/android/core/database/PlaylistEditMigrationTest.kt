package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.entity.PendingPlaylistEditEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** `pending_playlist_edits` as the migration builds it and the outbox's queries read it. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class PlaylistEditMigrationTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WanderDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun close() = db.close()

    /** The migration must build exactly the table Room expects, or upgraded installs fail to open. */
    @Test
    fun theMigrationBuildsTheTableRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = schema(sqlite)
        sqlite.execSQL("DROP TABLE pending_playlist_edits")
        MIGRATION_53_54.migrate(sqlite)
        assertEquals(expected, schema(sqlite))
    }

    @Test
    fun editsComeBackInTheOrderTheyWereMadeAndSettleOneByOne() = runBlocking {
        val edits = db.playlistEditDao()
        val first = edits.queue(edit("navidrome:p", "ADD", trackIds = "a"))
        edits.queue(edit("navidrome:q", "DELETE"))
        edits.queue(edit("navidrome:p", "REMOVE", trackIds = "a", fromIndex = 0))

        assertEquals(listOf("ADD", "DELETE", "REMOVE"), edits.pending().map { it.kind })
        edits.settle(first)
        assertEquals(listOf("REMOVE"), edits.pendingFor("navidrome:p").map { it.kind })
        edits.forget("navidrome:p")
        assertEquals(listOf("navidrome:q"), edits.pending().map { it.playlistId })
    }

    private fun edit(playlistId: String, kind: String, trackIds: String? = null, fromIndex: Int? = null) =
        PendingPlaylistEditEntity(
            playlistId = playlistId,
            kind = kind,
            trackIds = trackIds,
            fromIndex = fromIndex,
            queuedAt = 0
        )

    /** Each column's name, type, NOT NULL and key position, and the indices, as SQLite reports them. */
    private fun schema(sqlite: SupportSQLiteDatabase): List<String> {
        val columns = sqlite.query("PRAGMA table_info(`pending_playlist_edits`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }
        val indices = sqlite.query("PRAGMA index_list(`pending_playlist_edits`)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }
        return columns + indices.sorted()
    }
}
