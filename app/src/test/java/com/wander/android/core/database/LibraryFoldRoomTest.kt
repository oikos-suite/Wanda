package com.wander.android.core.database

import com.wander.android.data.repository.LibraryFold
import com.wander.android.data.repository.RecordingLinkRepository
import com.wander.android.data.repository.RecordingMergePreview
import com.wander.android.data.repository.RecordingRulesRepository
import com.wander.android.data.repository.RecordingSplitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** `LibraryFold` against a real database: what it writes, when it changes its mind, and likes. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class LibraryFoldRoomTest {
    private lateinit var db: WanderDatabase
    private lateinit var splits: RecordingSplitRepository
    private lateinit var fold: LibraryFold

    @Before
    fun open() {
        db = foldDatabase()
        splits = RecordingSplitRepository(db.recordingSplitDao())
        val rules = RecordingRulesRepository(splits, RecordingLinkRepository(db.recordingLinkDao()))
        fold = LibraryFold(db.trackFoldDao(), db.trackDao(), rules)
    }

    @After
    fun close() = db.close()

    private fun insert(vararg rows: com.wander.android.core.database.entity.TrackEntity) =
        runBlocking { db.trackDao().insertNewTracks(rows.toList()) }

    private fun stored() = runBlocking { db.trackFoldDao().getAllOnce().associate { it.trackId to it.keeperId } }

    private fun isLiked(id: String) = runBlocking { db.trackDao().getTrackById(id)?.isLiked == true }

    @Test
    fun aLyricVideoIsFoldedIntoItsSong() = runBlocking {
        insert(
            foldRow("navidrome:1", "One More Time"),
            foldRow("ytm:2", "One More Time (Lyrics)", durationMs = 334_000)
        )
        assertEquals(1, fold.refresh())
        assertEquals(mapOf("ytm:2" to "navidrome:1"), stored())
    }

    @Test
    fun refreshingTwiceChangesNothing() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("ytm:2", "One More Time (Lyrics)"))
        fold.refresh()
        val first = stored()
        assertEquals(1, fold.refresh())
        assertEquals(first, stored())
    }

    @Test
    fun aSongWithOneCopyFoldsNothing() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("navidrome:2", "Digital Love"))
        assertEquals(0, fold.refresh())
        assertTrue(stored().isEmpty())
    }

    @Test
    fun rowsThatAreNotTheUsersAreNeverFoldedOrShown() = runBlocking {
        insert(
            foldRow("navidrome:1", "One More Time"),
            foldRow("ytm:2", "One More Time", library = false),
            foldRow("podcast:3", "One More Time", episode = true)
        )
        assertEquals(0, fold.refresh())
    }

    @Test
    fun aLikedOrDownloadedCopyCountsAsTheUsers() = runBlocking {
        insert(
            foldRow("navidrome:1", "One More Time"),
            foldRow("ytm:2", "One More Time (Lyrics)", library = false, liked = true),
            foldRow("deezer:3", "One More Time (Official Video)", library = false, downloaded = true)
        )
        fold.refresh()
        assertEquals(mapOf("ytm:2" to "navidrome:1", "deezer:3" to "navidrome:1"), stored())
    }

    @Test
    fun keepingTwoRowsApartUndoesTheirFold() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("ytm:2", "One More Time (Lyrics)"))
        fold.refresh()
        val lyricVideo = db.trackDao().getTrackById("ytm:2")!!.toUnifiedTrack()
        val song = db.trackDao().getTrackById("navidrome:1")!!.toUnifiedTrack()
        splits.keepApart(lyricVideo, listOf(song))
        assertEquals(0, fold.refresh())
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aRowLeavingTheCollectionLeavesItsFold() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("ytm:2", "One More Time (Lyrics)"))
        fold.refresh()
        db.openHelper.writableDatabase.execSQL("UPDATE tracks SET isLibrary = 0 WHERE id = 'ytm:2'")
        assertEquals(0, fold.refresh())
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aLikeOnAnyCopyShowsOnTheRowShown() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("ytm:2", "One More Time (Lyrics)", liked = true))
        fold.refresh()
        assertTrue(isLiked("navidrome:1"))
    }

    @Test
    fun noLikeIsInventedForASongNobodyLiked() = runBlocking {
        insert(foldRow("navidrome:1", "One More Time"), foldRow("ytm:2", "One More Time (Lyrics)"))
        fold.refresh()
        assertFalse(isLiked("navidrome:1"))
        assertFalse(isLiked("ytm:2"))
    }

    @Test
    fun foldMatesNeverIncludeTheRowAskedAbout() = runBlocking {
        insert(
            foldRow("navidrome:1", "One More Time"),
            foldRow("ytm:2", "One More Time (Lyrics)"),
            foldRow("ytm:3", "One More Time (Official Video)", durationMs = 400_000)
        )
        fold.refresh()
        assertEquals(setOf("ytm:2", "ytm:3"), fold.foldMatesOf("navidrome:1").toSet())
        assertEquals(setOf("navidrome:1", "ytm:3"), fold.foldMatesOf("ytm:2").toSet())
        assertTrue(fold.foldMatesOf("navidrome:99").isEmpty())
    }

    /** Started once with the app, it folds what arrives later without being asked. */
    @Test
    fun startedItFoldsNewCopiesOnItsOwn() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            insert(foldRow("navidrome:1", "One More Time"))
            fold.start(scope)
            insert(foldRow("ytm:2", "One More Time (Lyrics)", durationMs = 340_000))
            withTimeout(15_000) {
                while (stored().isEmpty()) delay(100)
            }
            assertEquals(mapOf("ytm:2" to "navidrome:1"), stored())
        } finally {
            scope.cancel()
        }
    }

    /** The merge preview groups as the Library does, so a folded lyric video is there to keep apart. */
    @Test
    fun theMergePreviewShowsTheLibrarysFolds() = runBlocking {
        insert(
            foldRow("navidrome:1", "One More Time"),
            foldRow("ytm:2", "One More Time (Lyrics)", durationMs = 400_000)
        )
        val rules = RecordingRulesRepository(splits, RecordingLinkRepository(db.recordingLinkDao()))
        val report = RecordingMergePreview(db.trackDao(), splits, rules).preview()
        assertEquals(listOf("navidrome:1", "ytm:2"), report.groups.single().renditions.map { it.id })
        assertTrue(report.groups.single().needsReview)
    }
}
