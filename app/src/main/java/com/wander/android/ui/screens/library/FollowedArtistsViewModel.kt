package com.wander.android.ui.screens.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.database.dao.ArtistDao
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.RelatedArtist
import com.wander.android.data.repository.ArtistSubscriptionRepository
import com.wander.android.data.sources.agro.AgroArtistSubscription
import com.wander.android.ui.screens.home.FollowedRailPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the artists followed can say, one answer at a time. */
@Immutable
internal sealed interface FollowedArtistsState {
    data object Loading : FollowedArtistsState

    /** Follows live on the paired Agro server; without one there is nothing to ask. */
    data object NotPaired : FollowedArtistsState

    data object Failed : FollowedArtistsState

    data class Loaded(val artists: List<FollowedArtist>) : FollowedArtistsState {
        val fresh: Int get() = artists.count { it.fresh }
    }
}

/** One artist followed, and whether they have put something out that has not been opened yet. */
@Immutable
internal data class FollowedArtist(
    val artist: RelatedArtist,
    val followId: String,
    val release: Long,
    val fresh: Boolean
)

/**
 * The artists this account follows, for Artists with the Followed chip on.
 *
 * Asked of the server each time the tab is shown rather than cached: a follow is made on an artist
 * page one tap away, and a tab that lagged behind it would read as the follow not having worked.
 */
@HiltViewModel
internal class FollowedArtistsViewModel @Inject constructor(
    private val subscriptions: ArtistSubscriptionRepository,
    private val artistDao: ArtistDao,
    private val secureStorage: SecureStorage,
    private val prefs: FollowedRailPrefs
) : ViewModel() {

    private val _state = MutableStateFlow<FollowedArtistsState>(FollowedArtistsState.Loading)
    val state: StateFlow<FollowedArtistsState> = _state.asStateFlow()

    /** Whether there is a server to ask: without a paired Agro, Artists offers no Followed chip. */
    val isAvailable: Boolean get() = secureStorage.agroConfigured.value

    fun refresh() {
        if (!secureStorage.agroConfigured.value) {
            _state.value = FollowedArtistsState.NotPaired
            return
        }
        viewModelScope.launch {
            _state.value = subscriptions.subscribed().fold(
                onSuccess = { followed -> FollowedArtistsState.Loaded(withReleases(followed)) },
                onFailure = { FollowedArtistsState.Failed }
            )
        }
    }

    /**
     * Opening a "New" artist is reading the news, as on Home's rail: the badge goes, there and here,
     * until their next release.
     */
    fun onOpened(artist: FollowedArtist) {
        if (!artist.fresh) return
        prefs.markSeen(artist.followId, artist.release)
        val current = _state.value as? FollowedArtistsState.Loaded ?: return
        _state.value = current.copy(
            artists = current.artists.map { if (it.followId == artist.followId) it.copy(fresh = false) else it }
        )
    }

    /** [followed] by name, each with its newest release of the last two weeks, if any. */
    private suspend fun withReleases(followed: List<AgroArtistSubscription>): List<FollowedArtist> {
        val since = System.currentTimeMillis() / MILLIS_PER_SECOND - FRESH_WINDOW_SECONDS
        // An Agro without releases still has follows worth a portrait, just no badges.
        val latest = subscriptions.newReleases(since).getOrNull().orEmpty()
            .groupBy { it.artistId }
            .mapValues { (_, releases) -> releases.maxOf { it.updatedAt } }
        return followed
            .sortedBy { it.displayName.lowercase() }
            .map { artist ->
                val release = latest[artist.artistId] ?: 0L
                FollowedArtist(
                    // Blank id when no client has supplied a channel; the page opens by name.
                    artist = RelatedArtist(
                        artist.externalId.orEmpty(),
                        artist.displayName,
                        portraitFor(artist.displayName)
                    ),
                    followId = artist.artistId,
                    release = release,
                    fresh = release > 0L && release > prefs.seen(artist.artistId)
                )
            }
    }

    /** The cached artist-page portrait, else the cover of their most played track; null if neither. */
    private suspend fun portraitFor(name: String): String? =
        artistDao.getByName(name.lowercase())?.imageUrl ?: artistDao.trackArtworkFor(name)

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L

        /** The same two weeks Home's rail calls new. */
        const val FRESH_WINDOW_SECONDS = 14L * 24 * 60 * 60
    }
}
