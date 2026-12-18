package com.wander.android.fold

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The user's pins and the fingerprinter's links, which overrule the tags both ways. */
class RecordingFoldRulesTest {

    @Test
    fun `a lyric video the user kept apart stays apart`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Lyrics)", durationMs = 334_000),
            rules = rules(apart = listOf("navidrome:1" to "ytm:2"))
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `a pin on the clean pair keeps them apart`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time"),
            rules = rules(apart = listOf("ytm:2" to "navidrome:1"))
        )
        assertTrue(folds.isEmpty())
    }

    /** Kept apart from one row of a song is kept apart from the song: it may not slip in by another. */
    @Test
    fun `an upload kept apart from any row of a song stays out of it`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time", durationMs = 321_000),
            song("ytm:3", "One More Time (Lyrics)", durationMs = 334_000),
            rules = rules(apart = listOf("ytm:2" to "ytm:3"))
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `an upload kept apart from one copy joins the other`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time", durationMs = 320_000),
            song("navidrome:2", "One More Time", durationMs = 600_000),
            song("ytm:3", "One More Time (Official Video)", durationMs = 330_000),
            rules = rules(apart = listOf("navidrome:1" to "ytm:3"))
        )
        assertEquals(mapOf("ytm:3" to "navidrome:2"), folds)
    }

    @Test
    fun `a fingerprint link folds rows whose tags disagree`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "Track 01", artist = "Unknown", durationMs = 321_000),
            rules = rules(linked = listOf("navidrome:1" to "ytm:2"))
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `a pin beats a fingerprint link`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time"),
            rules = rules(apart = listOf("navidrome:1" to "ytm:2"), linked = listOf("navidrome:1" to "ytm:2"))
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `pins between unrelated rows change nothing`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Lyrics)", durationMs = 334_000),
            rules = rules(apart = listOf("navidrome:9" to "ytm:9"))
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }
}
