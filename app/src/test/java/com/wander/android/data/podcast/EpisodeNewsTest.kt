package com.wander.android.data.podcast

import java.time.Duration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpisodeNewsTest {
    private val now = 1_800_000_000_000

    @Test
    fun `an old episode under a new id is not announced`() {
        assertFalse(PodcastEpisodes.isNews(episode(daysAgo = 400), now))
        assertFalse(PodcastEpisodes.isNews(episode(daysAgo = 15), now))
    }

    @Test
    fun `a recent episode is, and one that says no date`() {
        assertTrue(PodcastEpisodes.isNews(episode(daysAgo = 13), now))
        assertTrue(PodcastEpisodes.isNews(episode(daysAgo = null), now))
    }

    private fun episode(daysAgo: Long?) = ParsedEpisode(
        guid = "g",
        title = "An episode",
        audioUrl = "https://a",
        mimeType = null,
        durationMs = 0,
        publishedAt = daysAgo?.let { now - Duration.ofDays(it).toMillis() },
        artworkUrl = null,
        chaptersUrl = null,
        transcripts = emptyList()
    )
}
