package com.wander.android.core.database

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

/**
 * The Offline list folds only into a row that is itself downloaded: it lists what plays without a
 * network, so a download must never be hidden behind a copy that needs one.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class TrackFoldOfflineRoomTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        db = foldDatabase()
        runBlocking {
            db.trackDao().insertNewTracks(
                listOf(
                    // Both downloaded: one row.
                    foldRow("ytm:1", "Veridis Quo", downloaded = true),
                    foldRow("deezer:2", "Veridis Quo (Lyrics)", downloaded = true),
                    // The shown row streams: the download stays listed.
                    foldRow("ytm:3", "Voyager"),
                    foldRow("navidrome:4", "Voyager", downloaded = true),
                    // The shown row is a local file, which Offline never lists: the download stays.
                    foldRow("local:5", "Aerodynamic"),
                    foldRow("ytm:6", "Aerodynamic", downloaded = true)
                )
            )
            db.trackFoldDao().replaceAll(
                listOf(
                    TrackFoldEntity("deezer:2", "ytm:1"),
                    TrackFoldEntity("navidrome:4", "ytm:3"),
                    TrackFoldEntity("ytm:6", "local:5")
                )
            )
        }
    }

    @After
    fun close() = db.close()

    private fun offline(sources: List<SourceType> = SourceType.entries) = runBlocking {
        db.libraryBrowseDao().observeDownloadedTracks(LibrarySort.TITLE.name, sources).first().map { it.id }
    }

    @Test
    fun twoDownloadsOfOneSongAreOneRow() {
        assertEquals(listOf("ytm:6", "ytm:1", "navidrome:4"), offline())
    }

    @Test
    fun aSourceFilterKeepsThatSourcesDownload() {
        assertEquals(listOf("deezer:2"), offline(listOf(SourceType.DEEZER)))
    }

    @Test
    fun theTracksTabStillShowsOneRowPerSong() = runBlocking {
        val ids = db.libraryBrowseDao().libraryTrackIds(LibrarySort.TITLE.name, SourceType.entries)
        assertEquals(listOf("local:5", "ytm:1", "ytm:3"), ids)
    }
}
