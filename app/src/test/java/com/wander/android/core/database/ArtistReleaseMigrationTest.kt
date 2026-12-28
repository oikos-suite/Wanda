package com.wander.android.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The migration must build exactly the tables Room expects, or upgraded installs fail to open. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class ArtistReleaseMigrationTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        db = foldDatabase()
    }

    @After
    fun close() = db.close()

    @Test
    fun theMigrationBuildsTheTablesRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = TABLES.map { schema(sqlite, it) }
        TABLES.forEach { sqlite.execSQL("DROP TABLE $it") }
        sqlite.execSQL("CREATE TABLE announced_releases (contentHash TEXT NOT NULL PRIMARY KEY)")

        MIGRATION_55_56.migrate(sqlite)

        assertEquals(expected, TABLES.map { schema(sqlite, it) })
        assertEquals(emptyList<String>(), schema(sqlite, "announced_releases"))
    }

    /** Each column's name, type, NOT NULL and key position, and the indices, as SQLite reports them. */
    private fun schema(sqlite: SupportSQLiteDatabase, table: String): List<String> {
        val columns = sqlite.query("PRAGMA table_info(`$table`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }
        val indices = sqlite.query("PRAGMA index_list(`$table`)").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
        }
        return columns + indices.sorted()
    }

    private companion object {
        val TABLES = listOf("followed_artists", "artist_releases")
    }
}
