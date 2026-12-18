package com.wander.android.core.database

import com.wander.android.core.database.entity.TrackFoldEntity
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The Library's lists with folds applied: one row per song, never none.
 *
 * One More Time is on Subsonic and as a YouTube lyric video, both liked; Around the World is a
 * Subsonic music video folded into a clean YouTube row the user never added; Digital Love is alone.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class TrackFoldListsRoomTest {
    private lateinit var db: WanderDatabase

    @Before
    fun open() {
        db = foldDatabase()
        runBlocking {
            db.trackDao().insertNewTracks(
                listOf(
                    foldRow("navidrome:1", "One More Time", liked = true, genre = "House"),
                    foldRow("ytm:2", "One More Time (Lyrics)", liked = true, genre = "House"),
                    foldRow("ytm:3", "Around the World", library = false),
                    foldRow("navidrome:4", "Around the World (Official Video)", genre = "Funk"),
                    foldRow("navidrome:5", "Digital Love", genre = "House")
                )
            )
            db.trackFoldDao().replaceAll(
                listOf(TrackFoldEntity("ytm:2", "navidrome:1"), TrackFoldEntity("navidrome:4", "ytm:3"))
            )
        }
    }

    @After
    fun close() = db.close()

    private val browse get() = db.libraryBrowseDao()
    private val every = SourceType.entries

    private fun ids(sources: List<SourceType> = every) = runBlocking {
        browse.libraryTrackIds(LibrarySort.TITLE.name, sources).toSet()
    }

    @Test
    fun aFoldedCopyLeavesTheTracksTab() {
        assertEquals(setOf("navidrome:1", "ytm:3", "navidrome:5"), ids())
    }

    @Test
    fun everyOrderShowsTheSameRows() {
        LibrarySort.entries.forEach { sort ->
            val rows = runBlocking { browse.libraryTrackIds(sort.name, every) }
            assertEquals(sort.name, setOf("navidrome:1", "ytm:3", "navidrome:5"), rows.toSet())
            assertEquals(sort.name, rows.size, rows.toSet().size)
        }
    }

    /** The clean row stands in for the copy the user added, even when it is not itself theirs. */
    @Test
    fun theRowShownCountsAsTheUsersWhenACopyOfItIs() = runBlocking {
        assertEquals(3, browse.observeLibraryTrackCount(every).first())
    }

    @Test
    fun playAllAndShuffleQueueOneRowPerSong() = runBlocking {
        val slice = browse.libraryTracksSlice(LibrarySort.TITLE.name, every, limit = 10, offset = 0)
        assertEquals(setOf("navidrome:1", "ytm:3", "navidrome:5"), slice.map { it.id }.toSet())
        val shuffled = browse.randomLibraryTracks(every, limit = 10)
        assertEquals(setOf("navidrome:1", "ytm:3", "navidrome:5"), shuffled.map { it.id }.toSet())
    }

    /** Narrowed to one source, a song whose shown row is elsewhere keeps its own row there. */
    @Test
    fun aSourceFilterNeverLosesTheSong() {
        assertEquals(setOf("navidrome:1", "navidrome:4", "navidrome:5"), ids(listOf(SourceType.NAVIDROME)))
    }

    /** YouTube Music alone holds the lyric video the user added, not the clean row they did not. */
    @Test
    fun aSourceFilterShowsOnlyWhatThatSourceHolds() {
        assertEquals(setOf("ytm:2"), ids(listOf(SourceType.YTMUSIC)))
    }

    @Test
    fun likedShowsOneHeartPerSong() = runBlocking {
        val liked = browse.observeLikedTracks(LibrarySort.TITLE.name, every).first()
        assertEquals(listOf("navidrome:1"), liked.map { it.id })
    }

    @Test
    fun likedNarrowedToOneSourceKeepsThatSourcesCopy() = runBlocking {
        val liked = browse.observeLikedTracks(LibrarySort.TITLE.name, listOf(SourceType.YTMUSIC)).first()
        assertEquals(listOf("ytm:2"), liked.map { it.id })
    }

    @Test
    fun genresCountEachSongOnce() = runBlocking {
        val genres = browse.observeLibraryGenres(every).first().associate { it.name to it.trackCount }
        assertEquals(2, genres["House"])
        assertEquals(null, genres["Funk"])
    }

    @Test
    fun aGenreListsEachSongOnce() = runBlocking {
        val house = browse.observeGenreTracks("house", every).first()
        assertEquals(listOf("navidrome:5", "navidrome:1"), house.map { it.id })
    }

    @Test
    fun anArtistCountsEachSongOnce() = runBlocking {
        val artists = browse.observeLibraryArtists(LibrarySort.TITLE.name, every).first()
        assertEquals(3, artists.single { it.name == "Daft Punk" }.trackCount)
    }

    @Test
    fun withNoFoldsEveryLibraryRowIsBack() = runBlocking {
        db.trackFoldDao().replaceAll(emptyList())
        assertEquals(setOf("navidrome:1", "ytm:2", "navidrome:4", "navidrome:5"), ids())
    }

    @Test
    fun aFoldWhoseShownRowIsGoneHidesNothing() = runBlocking {
        db.trackFoldDao().replaceAll(listOf(TrackFoldEntity("navidrome:5", "ytm:404")))
        assertTrue("navidrome:5" in ids())
    }

    @Test
    fun theListFollowsTheFoldsAsTheyChange() = runBlocking {
        val count = browse.observeLibraryTrackCount(every)
        val unfolded = async { withTimeout(10_000) { count.first { it == 4 } } }
        db.trackFoldDao().replaceAll(emptyList())
        assertEquals(4, unfolded.await())
    }
}
