package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.database.entity.TrackFoldEntity
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The Library's lists with `track_folds` applied: one row per song, never none. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class TrackFoldRoomTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WanderDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking {
            db.trackDao().insertNewTracks(
                listOf(
                    track("navidrome:1", "One More Time", SourceType.NAVIDROME, liked = true),
                    track("ytm:2", "One More Time (Lyrics)", SourceType.YTMUSIC, liked = true),
                    track("ytm:3", "Around the World", SourceType.YTMUSIC, library = false),
                    track("navidrome:4", "Around the World (Official Video)", SourceType.NAVIDROME),
                    track("navidrome:5", "Digital Love", SourceType.NAVIDROME)
                )
            )
            db.trackFoldDao().replaceAll(
                listOf(TrackFoldEntity("ytm:2", "navidrome:1"), TrackFoldEntity("navidrome:4", "ytm:3"))
            )
        }
    }

    @After
    fun close() = db.close()

    private fun ids(sources: List<SourceType> = SourceType.entries) = runBlocking {
        db.libraryBrowseDao().libraryTrackIds(LibrarySort.TITLE.name, sources).toSet()
    }

    @Test
    fun aFoldedCopyLeavesTheTracksTab() {
        assertEquals(setOf("navidrome:1", "ytm:3", "navidrome:5"), ids())
    }

    /** The clean row stands in for the copy the user added, even when it is not itself theirs. */
    @Test
    fun theRowShownCountsAsTheUsersWhenACopyOfItIs() = runBlocking {
        assertEquals(3, db.libraryBrowseDao().observeLibraryTrackCount(SourceType.entries).first())
    }

    /** Narrowed to one source, a song whose shown row is elsewhere keeps its own row there. */
    @Test
    fun aSourceFilterNeverLosesTheSong() {
        assertEquals(setOf("navidrome:1", "navidrome:4", "navidrome:5"), ids(listOf(SourceType.NAVIDROME)))
    }

    @Test
    fun likedShowsOneHeartPerSong() = runBlocking {
        val liked = db.libraryBrowseDao().observeLikedTracks(LibrarySort.TITLE.name, SourceType.entries).first()
        assertEquals(listOf("navidrome:1"), liked.map { it.id })
    }

    @Test
    fun foldMatesAreFoundFromEitherSide() = runBlocking {
        assertEquals(listOf("ytm:2"), db.trackFoldDao().foldMatesOf("navidrome:1"))
        assertEquals(listOf("navidrome:1"), db.trackFoldDao().foldMatesOf("ytm:2").filter { it != "ytm:2" })
    }

    /** The migration must build exactly the table Room expects, or upgraded installs fail to open. */
    @Test
    fun theMigrationBuildsTheTableRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = schema(sqlite)
        sqlite.execSQL("DROP TABLE track_folds")
        MIGRATION_54_55.migrate(sqlite)
        assertEquals(expected, schema(sqlite))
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

    private fun track(
        id: String,
        title: String,
        source: SourceType,
        liked: Boolean = false,
        library: Boolean = true
    ) = TrackEntity(
        id = id,
        sourceTrackId = id.substringAfter(':'),
        source = source,
        title = title,
        artist = "Daft Punk",
        album = null,
        albumId = null,
        artistId = null,
        durationMs = 300_000,
        artworkUrl = null,
        streamUri = null,
        trackNumber = null,
        discNumber = null,
        year = null,
        genre = null,
        bitRateKbps = null,
        format = null,
        isLiked = liked,
        isLibrary = library
    )
}
