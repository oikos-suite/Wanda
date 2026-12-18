package com.wander.android.fold

import com.wander.android.data.repository.RecordingFold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Which copy of a song the Library shows. */
class RecordingFoldKeeperTest {

    @Test
    fun `the clean title wins over an upload, even one on the device`() {
        val folds = foldsOf(
            song("ytm:1", "One More Time (Lyrics)", isDownloaded = true),
            song("deezer:2", "One More Time")
        )
        assertEquals(mapOf("ytm:1" to "deezer:2"), folds)
    }

    @Test
    fun `a copy on the device wins over a streamed one`() {
        val folds = foldsOf(song("navidrome:1", "One More Time"), song("ytm:2", "One More Time", isDownloaded = true))
        assertEquals(mapOf("navidrome:1" to "ytm:2"), folds)
    }

    @Test
    fun `a local file wins over a download`() {
        val folds = foldsOf(song("ytm:1", "One More Time", isDownloaded = true), song("local:2", "One More Time"))
        assertEquals(mapOf("ytm:1" to "local:2"), folds)
    }

    @Test
    fun `a copy in the collection wins over one seen in passing`() {
        val folds = foldsOf(
            song("ytm:1", "One More Time"),
            song("ytm:2", "One More Time", durationMs = 321_000),
            library = setOf("ytm:2")
        )
        assertEquals(mapOf("ytm:1" to "ytm:2"), folds)
    }

    @Test
    fun `otherwise the source ranking decides`() {
        val folds = foldsOf(
            song("deezer:1", "One More Time"),
            song("ytm:2", "One More Time"),
            song("navidrome:3", "One More Time")
        )
        assertEquals(mapOf("deezer:1" to "navidrome:3", "ytm:2" to "navidrome:3"), folds)
    }

    @Test
    fun `with every rule tied the first row stays first`() {
        val folds = foldsOf(song("ytm:1", "One More Time"), song("ytm:2", "One More Time", durationMs = 321_000))
        assertEquals(mapOf("ytm:2" to "ytm:1"), folds)
    }

    @Test
    fun `uploads alone show the one on the device`() {
        val folds = foldsOf(
            song("ytm:1", "One More Time (Lyrics)"),
            song("ytm:2", "One More Time (Official Video)", durationMs = 400_000, isDownloaded = true)
        )
        assertEquals(mapOf("ytm:1" to "ytm:2"), folds)
    }

    @Test
    fun `every folded row points at the shown row, never at another folded one`() {
        val groups = RecordingFold.groups(
            listOf(
                song("ytm:1", "One More Time (Lyrics)"),
                song("ytm:2", "One More Time (Official Video)", durationMs = 400_000),
                song("deezer:3", "One More Time"),
                song("navidrome:4", "One More Time")
            ),
            rules()
        )
        val folds = RecordingFold.folds(groups)
        assertEquals(setOf("navidrome:4"), folds.values.toSet())
        assertFalse("navidrome:4" in folds)
    }

    @Test
    fun `a song of one row folds nothing`() {
        assertEquals(emptyMap<String, String>(), RecordingFold.folds(listOf(listOf(song("ytm:1", "One More Time")))))
    }
}
