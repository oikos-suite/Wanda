package com.wander.android.data.repository

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.entity.TrackLyricsEntity
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.database.foldRow
import com.wander.android.core.network.HttpClientFactory
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricWord
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.sources.IMusicSource
import com.wander.android.data.sources.SourceCapabilities
import com.wander.android.data.sources.StreamInfo
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The time of each word through the real cache, and what becomes of lyrics kept without it. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class WordTimingCacheRoomTest {
    private lateinit var db: WanderDatabase
    private val server = Server()
    private val dao get() = db.trackLyricsDao()
    private val repository by lazy {
        val storage = SecureStorage(FakeSharedPreferences()).apply { setExternalLyricsEnabled(false) }
        LyricsRepository(setOf(server), dao, HttpClientFactory.ktorClient, storage)
    }

    @Before
    fun open() {
        db = foldDatabase()
    }

    @After
    fun close() = db.close()

    @Test
    fun theWordsComeBackFromTheCacheAsTheyWere() = runBlocking {
        server.answer = Result.success(Timed)
        assertEquals(Timed.lines, lyrics().lines)
        server.answer = Result.failure(IOException("offline"))

        val kept = lyrics()
        assertEquals(Timed.lines, kept.lines)
        assertEquals("Subsonic", kept.source)
        assertEquals(1, server.asked)
        // What is shared with the fleet and searched stays plain LRC.
        assertEquals("[00:01.000]Love love me", dao.getLyricsForTrack(ID)?.syncedLyrics)
        assertNull(repository.findWordTiming(ID))
        assertEquals(1, server.asked)
    }

    @Test
    fun lyricsKeptBeforeAreGivenTheirRealTiming() = runBlocking {
        dao.saveLyricsWithFts(Old)
        assertTrue(lyrics().lines.single().words.isEmpty())
        server.answer = Result.success(Timed)

        assertEquals(LyricsState.Present(Timed), repository.findWordTiming(ID))
        assertEquals(Timed.lines, lyrics().lines)
        assertNull(repository.findWordTiming(ID))
        assertEquals(1, server.asked)
    }

    @Test
    fun aServerWithNothingBetterIsAskedOnceAndTheKeptLyricsStay() = runBlocking {
        dao.saveLyricsWithFts(Old)
        server.answer = Result.success(Timed.copy(lines = listOf(LyricLine(900L, "Something else"))))

        repeat(2) { assertNull(repository.findWordTiming(ID)) }

        assertEquals(1, server.asked)
        assertEquals(Old.copy(wordsAsked = true), dao.getLyricsForTrack(ID))
    }

    @Test
    fun aServerThatIsDownOrDoesNotTimeWordsYetIsAskedAgainLater() = runBlocking {
        dao.saveLyricsWithFts(Old)
        server.answer = Result.failure(IOException("offline"))
        assertNull(repository.findWordTiming(ID))
        server.timesWords = false
        assertNull(repository.findWordTiming(ID))
        assertEquals(Old, dao.getLyricsForTrack(ID))

        server.timesWords = true
        server.answer = Result.success(Timed)
        assertEquals(LyricsState.Present(Timed), repository.findWordTiming(ID))
    }

    @Test
    fun lyricsBorrowedFromAnotherSourceAreAskedAboutHere() = runBlocking {
        val local = "${SourceType.LOCAL.idPrefix}9"
        db.trackDao().upsertTracks(listOf(foldRow(local, "T"), foldRow(ID, "T")))
        dao.saveLyricsWithFts(Old.copy(trackId = local, wordsAsked = true))
        server.answer = Result.success(Timed)

        assertTrue(lyrics().lines.single().words.isEmpty())
        assertEquals(LyricsState.Present(Timed), repository.findWordTiming(ID))
    }

    private suspend fun lyrics(): LyricsData =
        (repository.getLyrics(ID, "T", "Daft Punk") as LyricsState.Present).lyrics

    private class Server : IMusicSource {
        var answer: Result<LyricsData?> = Result.success(null)
        var timesWords = true
        var asked = 0
        override val sourceType = SourceType.NAVIDROME
        override val displayName = "Fake"
        override val capabilities = SourceCapabilities(lyrics = true)
        override val isConfigured = MutableStateFlow(true)
        override suspend fun search(query: String): Result<List<UnifiedTrack>> = Result.success(emptyList())
        override suspend fun getStreamInfo(trackId: String): Result<StreamInfo> =
            Result.failure(UnsupportedOperationException())
        override suspend fun timesWords() = timesWords
        override suspend fun getLyrics(trackId: String): Result<LyricsData?> = answer.also { asked++ }
    }

    private companion object {
        const val ID = "navidrome:1"
        val Timed = LyricsData(
            trackId = ID,
            isSynced = true,
            lines = listOf(
                LyricLine(
                    1_000L,
                    "Love love me",
                    words = listOf(LyricWord("love", 1_400L, 1_900L, at = 5), LyricWord("me", 1_900L, 2_300L, at = 10))
                )
            ),
            source = "Subsonic"
        )
        val Old = TrackLyricsEntity(ID, "Love love me", "[00:01.000]Love love me", "Subsonic", syncedAt = 5)
    }
}
