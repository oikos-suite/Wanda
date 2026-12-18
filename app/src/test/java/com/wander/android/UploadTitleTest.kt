package com.wander.android

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.TrackNormalizer
import com.wander.android.data.repository.UploadTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which titles are a video or lyric upload of a song, and which song they name. */
class UploadTitleTest {

    private fun track(title: String, artist: String = "Daft Punk") =
        UnifiedTrack(id = "ytm:1", source = SourceType.YTMUSIC, title = title, artist = artist, durationMs = 1)

    private fun key(title: String, artist: String = "Daft Punk") = TrackNormalizer.keyOf(track(title, artist))

    @Test
    fun `every upload marker is recognised, in any bracket or case`() {
        listOf(
            "One More Time (Lyrics)",
            "One More Time [lyrics]",
            "One More Time - Lyric",
            "One More Time (Lyric Video)",
            "One More Time (Official Video)",
            "One More Time (OFFICIAL MUSIC VIDEO)",
            "One More Time (Official Lyric Video)",
            "One More Time (Official Lyrics Video)",
            "One More Time (Official Audio)",
            "One More Time (Official HD Video)",
            "One More Time (Official 4K Video)",
            "One More Time (Official Visualizer)",
            "One More Time (Visualizer)",
            "One More Time (Visualiser)",
            "One More Time [MV]",
            "One More Time | Lyrics"
        ).forEach { title -> assertTrue(title, UploadTitle.isUpload(title)) }
    }

    @Test
    fun `release words that are not uploads are not taken for one`() {
        listOf(
            "One More Time",
            "One More Time (Remastered 2011)",
            "One More Time (Live)",
            "One More Time (Radio Edit)",
            "One More Time (Audio)",
            "Video Games",
            "Official",
            "Lyrical Ballad",
            "Mvp",
            "Audiovisual"
        ).forEach { title -> assertFalse(title, UploadTitle.isUpload(title)) }
    }

    /** A song called "Lyrics" is a song: there is nothing left once the marker is gone. */
    @Test
    fun `a title that is only a marker is a song`() {
        assertFalse(UploadTitle.isUpload("Lyrics"))
        assertFalse(UploadTitle.isUpload("(Official Video)"))
        assertFalse(UploadTitle.isUpload("Visualizer"))
    }

    @Test
    fun `a clean title stands only for itself`() {
        assertEquals(setOf(key("One More Time")), UploadTitle.keysOf(track("One More Time")))
    }

    /** "Song (Live)" with a dash in it is still a clean title, never split into artist and song. */
    @Test
    fun `a clean title with a dash is never split`() {
        val clean = track("Harder, Better - Faster")
        assertEquals(setOf(TrackNormalizer.keyOf(clean)), UploadTitle.keysOf(clean))
    }

    @Test
    fun `an upload stands for the song without its markers`() {
        listOf("One More Time (Lyrics)", "One More Time (Official Lyric Video)", "One More Time (Visualiser)")
            .forEach { title -> assertTrue(title, key("One More Time") in UploadTitle.keysOf(track(title))) }
    }

    @Test
    fun `an upload credited to a channel stands for the artist it names`() {
        listOf(
            "Daft Punk - One More Time (Lyrics)",
            "Daft Punk – One More Time (Lyrics)",
            "Daft Punk — One More Time [MV]"
        )
            .forEach { title ->
                assertTrue(title, key("One More Time") in UploadTitle.keysOf(track(title, artist = "7clouds")))
            }
    }

    @Test
    fun `the named artist loses its guests and accents like any artist`() {
        val keys = UploadTitle.keysOf(track("Beyoncé feat. Jay-Z - Crazy in Love (Official Video)", artist = "Vevo"))
        assertTrue(key("Crazy in Love", artist = "Beyonce") in keys)
    }

    @Test
    fun `a dash with nothing on one side names no artist`() {
        val keys = UploadTitle.keysOf(track(" - One More Time (Lyrics)", artist = "7clouds"))
        assertEquals(setOf(key("One More Time", artist = "7clouds")), keys)
    }

    /** A live take's lyric video still names the live take, so it never joins the studio cut. */
    @Test
    fun `variant markers survive the markers' removal`() {
        val keys = UploadTitle.keysOf(track("One More Time (Live) (Lyrics)"))
        assertTrue(key("One More Time (Live)") in keys)
        assertFalse(key("One More Time") in keys)
    }
}
