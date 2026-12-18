package com.wander.android.fold

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which rows become one song, and which never may. */
class RecordingFoldMatchingTest {

    @Test
    fun `a lyric video folds into the song whatever its length`() {
        val folds =
            foldsOf(song("navidrome:1", "One More Time"), song("ytm:2", "One More Time (Lyrics)", durationMs = 334_000))
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `a music video minutes longer still folds into the song`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Official Music Video)", durationMs = 520_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `an upload credited to a lyrics channel folds into the artist's song`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "Daft Punk - One More Time (Official Video)", artist = "7clouds", durationMs = 380_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `an upload whose marker the matcher does not strip still folds`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Official Lyric Video)", durationMs = 340_000),
            song("ytm:3", "One More Time (Visualiser)", durationMs = 300_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1", "ytm:3" to "navidrome:1"), folds)
    }

    @Test
    fun `two uploads of one song with no clean copy become one row`() {
        val folds = foldsOf(
            song("ytm:1", "One More Time (Lyrics)", durationMs = 322_000),
            song("ytm:2", "One More Time (Official Music Video)", durationMs = 390_000)
        )
        assertEquals(1, folds.size)
    }

    @Test
    fun `the same song from three sources within the length tolerance is one row`() {
        val groups = groupsOf(
            song("local:1", "One More Time", durationMs = 320_000),
            song("navidrome:2", "One More Time", durationMs = 322_500),
            song("deezer:3", "One More Time (Remastered 2011)", durationMs = 318_000)
        )
        assertEquals(setOf(listOf("local:1", "navidrome:2", "deezer:3")), groups)
    }

    /** A clean title never joins another on tags alone: length still decides, as it always has. */
    @Test
    fun `a longer cut under a clean title stays its own row`() {
        val folds =
            foldsOf(song("navidrome:1", "One More Time"), song("navidrome:2", "One More Time", durationMs = 600_000))
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `a clean row with no length is never folded on tags alone`() {
        val folds = foldsOf(song("navidrome:1", "One More Time"), song("ytm:2", "One More Time", durationMs = 0))
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `an upload with no length folds into its song`() {
        val folds =
            foldsOf(song("navidrome:1", "One More Time"), song("ytm:2", "One More Time (Lyrics)", durationMs = 0))
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `a live take is never folded into the studio song`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Live) [Official Video]", durationMs = 410_000)
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `a live take's lyric video folds into the live take`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("navidrome:2", "One More Time (Live)", durationMs = 400_000),
            song("ytm:3", "One More Time (Live) (Lyrics)", durationMs = 430_000)
        )
        assertEquals(mapOf("ytm:3" to "navidrome:2"), folds)
    }

    @Test
    fun `remixes, acoustic and slowed uploads keep their own rows`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time"),
            song("ytm:2", "One More Time (Remix) (Lyrics)", durationMs = 280_000),
            song("ytm:3", "One More Time (Acoustic) [Official Video]", durationMs = 250_000),
            song("ytm:4", "One More Time (Slowed) (Lyrics)", durationMs = 400_000)
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `another artist's song of the same name is not folded`() {
        val folds = foldsOf(
            song("navidrome:1", "Hello", artist = "Adele"),
            song("ytm:2", "Hello (Lyrics)", artist = "Lionel Richie", durationMs = 250_000)
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `another song by the same artist is not folded`() {
        val folds = foldsOf(song("navidrome:1", "One More Time"), song("ytm:2", "Digital Love (Lyrics)"))
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `accents and guests do not keep an upload apart`() {
        val folds = foldsOf(
            song("navidrome:1", "Crazy in Love", artist = "Beyoncé feat. Jay-Z", durationMs = 236_000),
            song("ytm:2", "Beyonce ft. Jay Z - Crazy In Love (Official Video)", artist = "Vevo", durationMs = 300_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `an upload joins the clean copy closest to it in length`() {
        val folds = foldsOf(
            song("navidrome:1", "One More Time", durationMs = 320_000),
            song("navidrome:2", "One More Time", durationMs = 600_000),
            song("ytm:3", "One More Time (Official Video)", durationMs = 580_000)
        )
        assertEquals(mapOf("ytm:3" to "navidrome:2"), folds)
    }

    @Test
    fun `nothing to fold leaves every row its own group`() {
        assertTrue(foldsOf().isEmpty())
        assertEquals(setOf(listOf("ytm:1")), groupsOf(song("ytm:1", "One More Time")))
    }

    @Test
    fun `the same row twice is one row`() {
        val row = song("ytm:1", "One More Time")
        assertEquals(setOf(listOf("ytm:1")), groupsOf(row, row))
    }
}
