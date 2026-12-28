package com.wander.android.data.repository

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.database.foldRow
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The index answers from what it holds and catches up behind the search, never in front of it. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LibrarySearchIndexTest {
    private lateinit var db: WanderDatabase
    private lateinit var index: LibrarySearchIndex

    @Before
    fun open() {
        db = foldDatabase()
        index = LibrarySearchIndex(db, rebuildAfterMs = 0)
    }

    @After
    fun close() = db.close()

    private suspend fun ids(query: String) = index.tracks(query, 10).map { it.id }

    /** Waits for the rebuild a search started, which runs behind it. */
    private suspend fun eventually(query: String, expected: List<String>) = withTimeout(10_000) {
        while (ids(query) != expected) delay(20)
    }

    @Test
    fun theFirstSearchReadsTheLibrary() = runBlocking {
        db.trackDao().insertNewTracks(listOf(foldRow("local:1", "One More Time")))
        assertEquals(listOf("local:1"), ids("daft one more"))
    }

    @Test
    fun aSongAddedAfterTheFirstSearchIsFoundOnceTheIndexCatchesUp() = runBlocking {
        db.trackDao().insertNewTracks(listOf(foldRow("local:1", "One More Time")))
        assertEquals(listOf("local:1"), ids("one more"))
        db.trackDao().insertNewTracks(listOf(foldRow("local:2", "Aérodynamic")))
        eventually("aerodynamic", listOf("local:2"))
        assertEquals(listOf("local:1"), ids("one more"))
    }

    @Test
    fun warmingReadsTheLibraryBeforeAnySearch() = runBlocking {
        db.trackDao().insertNewTracks(listOf(foldRow("local:1", "Digital Love")))
        index.warm()
        eventually("digital", listOf("local:1"))
    }

    @Test
    fun anArtistIsFoundWithTheSongsTheyHaveInTheLibrary() = runBlocking {
        db.trackDao().insertNewTracks(listOf(foldRow("local:1", "One More Time"), foldRow("local:2", "Aerodynamic")))

        val found = index.artists("daft", setOf(SourceType.LOCAL), 5)

        assertEquals(listOf("Daft Punk" to 2), found.map { it.name to it.songs })
        assertEquals(emptyList<String>(), index.artists("daft", setOf(SourceType.NAVIDROME), 5).map { it.name })
    }
}
