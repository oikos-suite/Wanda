package com.wander.android.ui.screens.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.EpisodeItem
import com.wander.android.data.model.EpisodeState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.EpisodeProgressRepository
import com.wander.android.data.repository.PodcastRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Episodes of one show, newest listened first. The show is the episode's artist on YouTube. */
@Immutable
data class PodcastShow(val name: String, val episodes: List<EpisodeItem>)

@Immutable
data class PodcastsUiState(
    val continueListening: List<EpisodeItem> = emptyList(),
    /** Every saved and heard episode; the Library's chips narrow them, see [podcastShows]. */
    val episodes: List<EpisodeItem> = emptyList()
)

/**
 * [episodes] narrowed by the Podcasts chips that are on, grouped by show. In progress and Unplayed
 * are listening states, of which an episode has one; Offline keeps the downloaded.
 */
internal fun podcastShows(episodes: List<EpisodeItem>, filters: Set<LibraryFilter>): List<PodcastShow> {
    val state = when {
        LibraryFilter.IN_PROGRESS in filters -> EpisodeState.IN_PROGRESS
        LibraryFilter.UNPLAYED in filters -> EpisodeState.UNPLAYED
        else -> null
    }
    val offline = LibraryFilter.OFFLINE in filters
    return episodes
        .filter { (state == null || it.state == state) && (!offline || it.track.isDownloaded) }
        .groupBy { it.track.artist }
        .map { (name, items) -> PodcastShow(name, items) }
}

/**
 * The Library's Podcasts tab.
 *
 * Its own ViewModel rather than more flows on `LibraryViewModel`: nothing here is shared with the
 * music tabs, and episodes are sorted by listening state, which songs do not have.
 */
@HiltViewModel
class PodcastsViewModel @Inject constructor(
    private val episodeProgress: EpisodeProgressRepository,
    podcasts: PodcastRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    val uiState: StateFlow<PodcastsUiState> = combine(
        episodeProgress.episodes,
        episodeProgress.inProgress
    ) { episodes, inProgress ->
        val byId = episodes.associateBy { it.track.id }
        PodcastsUiState(
            // Ordered by when each was last heard, which `inProgress` carries and `episodes` does not.
            continueListening = inProgress.mapNotNull { byId[it.id] },
            episodes = episodes
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PodcastsUiState())

    /**
     * New episodes of subscribed feeds, minus the ones already started, which Continue listening
     * shows. Capped: the Inbox is a glance, and the full list is one subscription away.
     */
    val inbox: StateFlow<List<UnifiedTrack>> = combine(podcasts.inbox, episodeProgress.inProgress) { inbox, started ->
        val startedIds = started.mapTo(mutableSetOf()) { it.id }
        inbox.filter { it.id !in startedIds }.take(INBOX_LIMIT)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hasSubscriptions: StateFlow<Boolean> = podcasts.subscriptions
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Plays one episode on its own. Queueing the rest of a show after it would roll straight into
     * another hour of audio the listener did not choose, which a song list gets away with and a
     * podcast does not. Resume is handled by `PlaybackCoordinator`.
     */
    fun play(episode: UnifiedTrack) = playerConnection.play(listOf(episode), 0)

    /** "Reset progress" in the episode's menu. */
    fun resetProgress(episode: UnifiedTrack) {
        viewModelScope.launch { episodeProgress.reset(episode.id) }
    }

    private companion object {
        const val INBOX_LIMIT = 20
    }
}
