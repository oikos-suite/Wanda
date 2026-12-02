package com.wander.android.ui.screens.library

import com.wander.android.data.model.EpisodeItem
import com.wander.android.data.model.EpisodeState
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the Podcasts chips keep of the saved episodes, grouped by show. */
class PodcastShowsTest {

    private val episodes = listOf(
        episode("a1", show = "A", EpisodeState.IN_PROGRESS, downloaded = true),
        episode("a2", show = "A", EpisodeState.UNPLAYED, downloaded = false),
        episode("b1", show = "B", EpisodeState.UNPLAYED, downloaded = true),
        episode("b2", show = "B", EpisodeState.FINISHED, downloaded = false)
    )

    private fun ids(filters: Set<LibraryFilter>) =
        podcastShows(episodes, filters).map { show -> show.name to show.episodes.map { it.track.id } }

    @Test
    fun noChipKeepsEveryEpisodeByShow() {
        assertEquals(listOf("A" to listOf("a1", "a2"), "B" to listOf("b1", "b2")), ids(emptySet()))
    }

    @Test
    fun aListeningStateKeepsOnlyThatState() {
        assertEquals(listOf("A" to listOf("a2"), "B" to listOf("b1")), ids(setOf(LibraryFilter.UNPLAYED)))
    }

    @Test
    fun offlineCombinesWithAListeningState() {
        assertEquals(
            listOf("B" to listOf("b1")),
            ids(setOf(LibraryFilter.UNPLAYED, LibraryFilter.OFFLINE))
        )
    }

    @Test
    fun aShowWithNothingLeftIsNotListed() {
        assertEquals(listOf("A" to listOf("a1")), ids(setOf(LibraryFilter.IN_PROGRESS)))
    }

    private fun episode(id: String, show: String, state: EpisodeState, downloaded: Boolean) = EpisodeItem(
        track = UnifiedTrack(
            id = id,
            source = SourceType.YTMUSIC,
            title = id,
            artist = show,
            isEpisode = true,
            isDownloaded = downloaded
        ),
        state = state,
        fraction = 0f
    )
}
