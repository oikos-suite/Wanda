package com.wander.android.ui.screens.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.database.dao.ArtistDao
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.ArtistSubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * One face on Home's rail of followed artists.
 *
 * [release] is the catalogue position of their newest release from the last fortnight, or 0 when
 * there is none, and [releaseTitle] what it is called, when the server knows. [fresh] holds until
 * the artist is opened; [turn] is true only the first time the
 * fresh face is shown, so its halo goes round once per release rather than on every visit.
 */
@Immutable
internal data class RailArtist(
    val artistId: String,
    val name: String,
    val channelId: String?,
    val portrait: String?,
    val release: Long,
    val releaseTitle: String?,
    val fresh: Boolean,
    val turn: Boolean
)

/**
 * The artists this account follows, newest releases first, for the rail under Home's greeting.
 *
 * Asked of the paired Agro server once per visit to Home. Without a server, or when it cannot be
 * reached, the rail is simply absent: it is a shortcut, and the Library's Followed tab is where
 * the failure is spelled out.
 */
@HiltViewModel
internal class FollowedRailViewModel @Inject constructor(
    private val subscriptions: ArtistSubscriptionRepository,
    private val artistDao: ArtistDao,
    private val secureStorage: SecureStorage,
    private val prefs: FollowedRailPrefs
) : ViewModel() {

    private val _artists = MutableStateFlow<List<RailArtist>>(emptyList())
    val artists: StateFlow<List<RailArtist>> = _artists.asStateFlow()

    init {
        if (secureStorage.agroConfigured.value) viewModelScope.launch { load() }
    }

    /** The halo has gone round; it will not again for this release. */
    fun onTurned(artist: RailArtist) {
        prefs.markTurned(artist.artistId, artist.release)
    }

    /** Opening the artist is what reading the news means; the halo stops being coloured. */
    fun onOpened(artist: RailArtist) {
        if (!artist.fresh) return
        prefs.markSeen(artist.artistId, artist.release)
        _artists.update { list -> list.map { if (it.artistId == artist.artistId) it.copy(fresh = false) else it } }
    }

    private suspend fun load() {
        val followed = subscriptions.subscribed().getOrNull() ?: return
        if (followed.isEmpty()) return
        val since = System.currentTimeMillis() / MILLIS_PER_SECOND - FRESH_WINDOW_SECONDS
        // An Agro without releases still has follows worth a shortcut, just no halos.
        val latest = subscriptions.newReleases(since).getOrNull().orEmpty()
            .groupBy { it.artistId }
            .mapValues { (_, releases) -> releases.maxBy { it.updatedAt } }
        _artists.value = followed
            .map { artist ->
                val newest = latest[artist.artistId]
                val release = newest?.updatedAt ?: 0L
                val fresh = release > 0L && release > prefs.seen(artist.artistId)
                RailArtist(
                    artistId = artist.artistId,
                    name = artist.displayName,
                    channelId = artist.externalId?.takeIf { it.isNotBlank() },
                    portrait = portraitFor(artist.displayName),
                    release = release,
                    releaseTitle = newest?.let { it.title ?: it.album }?.takeIf(String::isNotBlank),
                    fresh = fresh,
                    turn = fresh && release > prefs.turned(artist.artistId)
                )
            }
            .sortedWith(compareByDescending<RailArtist> { it.fresh }.thenBy { it.name.lowercase() })
            .take(RAIL_SIZE)
    }

    /** The cached artist-page portrait, else the cover of their most played track; null if neither. */
    private suspend fun portraitFor(name: String): String? =
        artistDao.getByName(name.lowercase())?.imageUrl ?: artistDao.trackArtworkFor(name)

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
        const val FRESH_WINDOW_SECONDS = 14L * 24 * 60 * 60
        const val RAIL_SIZE = 16
    }
}
