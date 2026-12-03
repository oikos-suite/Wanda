package com.wander.android.data.history

import com.wander.android.core.database.dao.OwnPlay
import org.junit.Assert.assertEquals
import org.junit.Test

/** When an imported listen is a play Wanda already has. */
class HistoryImportDedupTest {

    private fun listen(start: Long, title: String = "Neon", artist: String = "Justice") =
        ImportedListen(title, artist, null, 0L, start, "lastfm:$start:$artist|$title")

    /** A play here of a 4-minute track, counted three minutes after [start]. */
    private fun own(start: Long, title: String = "Neon", artist: String = "Justice") =
        OwnPlay(playedAt = start * 1000 + 180_000, title = title, artist = artist, durationMs = 240_000)

    @Test
    fun `own scrobble coming back is dropped`() {
        assertEquals(emptyList<ImportedListen>(), HistoryImportDedup.fresh(listOf(listen(1_000)), listOf(own(1_010))))
    }

    @Test
    fun `names are compared the way the library compares them`() {
        val fresh = HistoryImportDedup.fresh(listOf(listen(1_000, "NEON", "justice")), listOf(own(1_000)))
        assertEquals(0, fresh.size)
    }

    @Test
    fun `a listen outside the window is new`() {
        val late = own(1_000 + HistoryImportDedup.WINDOW_SECONDS + 1)
        val fresh = HistoryImportDedup.fresh(listOf(listen(1_000)), listOf(late))
        assertEquals(1, fresh.size)
    }

    @Test
    fun `one play here stands for one listen only`() {
        val fresh = HistoryImportDedup.fresh(listOf(listen(1_000), listen(1_030)), listOf(own(1_000)))
        assertEquals(listOf(1_030L), fresh.map { it.startedAtSeconds })
    }

    @Test
    fun `window covers a play counted four minutes after the last start`() {
        val window = HistoryImportDedup.window(listOf(listen(2_000), listen(1_000)))!!
        assertEquals((1_000 - HistoryImportDedup.WINDOW_SECONDS) * 1000, window.first)
        assertEquals((2_000 + HistoryImportDedup.WINDOW_SECONDS) * 1000 + 240_000, window.last)
    }
}
