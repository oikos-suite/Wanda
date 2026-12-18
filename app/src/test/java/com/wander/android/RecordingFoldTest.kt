package com.wander.android

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.RecordingFold
import com.wander.android.data.repository.RecordingLinkSet
import com.wander.android.data.repository.RecordingRules
import com.wander.android.data.repository.SplitSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** One row per song in the Library, without ever folding a different performance away. */
class RecordingFoldTest {

    private fun track(
        id: String,
        title: String,
        artist: String = "Daft Punk",
        durationMs: Long = 320_000,
        source: SourceType = SourceType.YTMUSIC,
        isDownloaded: Boolean = false
    ) = UnifiedTrack(
        id = id,
        source = source,
        title = title,
        artist = artist,
        durationMs = durationMs,
        isDownloaded = isDownloaded
    )

    private fun folds(vararg tracks: UnifiedTrack, rules: RecordingRules = RecordingRules.NONE) =
        RecordingFold.folds(RecordingFold.groups(tracks.toList(), rules))

    @Test
    fun `a lyric video folds into the song whatever its length`() {
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("ytm:2", "One More Time (Lyrics)", durationMs = 334_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `an upload credited to a lyrics channel folds into the artist's song`() {
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("ytm:2", "Daft Punk - One More Time (Official Video)", artist = "7clouds", durationMs = 380_000)
        )
        assertEquals(mapOf("ytm:2" to "navidrome:1"), folds)
    }

    @Test
    fun `two uploads of one song with no clean copy become one row`() {
        val folds = folds(
            track("ytm:1", "One More Time (Lyrics)", durationMs = 322_000),
            track("ytm:2", "One More Time (Official Music Video)", durationMs = 390_000)
        )
        assertEquals(1, folds.size)
    }

    @Test
    fun `the same song from two sources keeps the copy on the device`() {
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("ytm:2", "One More Time", durationMs = 321_000, isDownloaded = true)
        )
        assertEquals(mapOf("navidrome:1" to "ytm:2"), folds)
    }

    /** A clean title never joins another on tags alone: length still decides, as it always has. */
    @Test
    fun `a longer cut under a clean title stays its own row`() {
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("navidrome:2", "One More Time", durationMs = 600_000, source = SourceType.NAVIDROME)
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `a live take is never folded into the studio song`() {
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("ytm:2", "One More Time (Live) [Official Video]", durationMs = 410_000)
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `a pair the user kept apart stays apart`() {
        val rules = RecordingRules(SplitSet.of(listOf("navidrome:1" to "ytm:2")), RecordingLinkSet.EMPTY)
        val folds = folds(
            track("navidrome:1", "One More Time", source = SourceType.NAVIDROME),
            track("ytm:2", "One More Time (Lyrics)", durationMs = 334_000),
            rules = rules
        )
        assertTrue(folds.isEmpty())
    }

    @Test
    fun `another artist's song of the same name is not folded`() {
        val folds = folds(
            track("navidrome:1", "Hello", artist = "Adele", source = SourceType.NAVIDROME),
            track("ytm:2", "Hello (Lyrics)", artist = "Lionel Richie", durationMs = 250_000)
        )
        assertTrue(folds.isEmpty())
    }
}
