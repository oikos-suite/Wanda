package com.wander.android.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.database.dao.ArtistDao
import com.wander.android.core.database.dao.ListenedArtistDao
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.ArtistSubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The artists for the rail under Home's greeting: whoever this phone has been playing lately, and
 * the artists this account follows, those with a new release first. See [railOrder].
 *
 * Read once per visit to Home. Listening comes from the history on this phone, so the rail is
 * there even with no server at all. Follows are asked of the paired Agro server; without one, or
 * when it cannot be reached, the rail is made of listening alone: it is a shortcut, and the
 * Library's Followed tab is where the failure is spelled out.
 */
@HiltViewModel
internal class ArtistRailViewModel @Inject constructor(
    private val subscriptions: ArtistSubscriptionRepository,
    private val listening: ListenedArtistDao,
    private val artistDao: ArtistDao,
    private val secureStorage: SecureStorage,
    private val prefs: FollowedRailPrefs
) : ViewModel() {

    private val _artists = MutableStateFlow<List<RailArtist>>(emptyList())
    val artists: StateFlow<List<RailArtist>> = _artists.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    /** The halo has gone round; it will not again for this release. */
    fun onTurned(artist: RailArtist) {
        artist.followId?.let { prefs.markTurned(it, artist.release) }
    }

    /** Opening the artist is what reading the news means; the halo stops being coloured. */
    fun onOpened(artist: RailArtist) {
        val id = artist.followId?.takeIf { artist.fresh } ?: return
        prefs.markSeen(id, artist.release)
        _artists.update { list -> list.map { if (it.followId == id) it.copy(fresh = false) else it } }
    }

    private suspend fun load() {
        coroutineScope {
            val followed = async { followedArtists() }
            val now = System.currentTimeMillis()
            val listened = listenedArtists(
                listening.listenedCredits(now - LISTEN_WINDOW_MS, now, HALF_LIFE_MS, CREDIT_LIMIT)
            )
            // A server nearby answers within a breath, and the rail then appears once, whole. A slow
            // one must not hold back the faces this phone already knows: they show, and the follows
            // join them when the answer comes.
            val answered = withTimeoutOrNull(FOLLOWS_WAIT_MS) { followed.await() }
            publish(listened, answered.orEmpty())
            if (answered == null) publish(listened, followed.await())
        }
    }

    private suspend fun publish(listened: List<RailArtist>, followed: List<RailArtist>) {
        _artists.value = railOrder(listened, followed, RAIL_SIZE).map { it.copy(portrait = portraitFor(it.name)) }
    }

    /** Followed artists with their newest release, if any; empty without a server that answers. */
    private suspend fun followedArtists(): List<RailArtist> {
        val followed = if (secureStorage.agroConfigured.value) {
            subscriptions.subscribed().getOrNull().orEmpty()
        } else {
            emptyList()
        }
        if (followed.isEmpty()) return emptyList()
        val since = System.currentTimeMillis() / MILLIS_PER_SECOND - FRESH_WINDOW_SECONDS
        // An Agro without releases still has follows worth a face, just no halos.
        val latest = subscriptions.newReleases(since).getOrNull().orEmpty()
            .groupBy { it.artistId }
            .mapValues { (_, releases) -> releases.maxBy { it.updatedAt } }
        return followed.map { artist ->
            val newest = latest[artist.artistId]
            val release = newest?.updatedAt ?: 0L
            val fresh = release > 0L && release > prefs.seen(artist.artistId)
            RailArtist(
                name = artist.displayName,
                pageId = artist.externalId?.takeIf { it.isNotBlank() },
                followId = artist.artistId,
                release = release,
                releaseTitle = newest?.let { it.title ?: it.album }?.takeIf(String::isNotBlank),
                fresh = fresh,
                turn = fresh && release > prefs.turned(artist.artistId)
            )
        }
    }

    /** The cached artist-page portrait, else the cover of their most played track; null if neither. */
    private suspend fun portraitFor(name: String): String? =
        artistDao.getByName(name.lowercase())?.imageUrl ?: artistDao.trackArtworkFor(name)

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
        const val DAY_MS = 24L * 60 * 60 * 1_000
        const val LISTEN_WINDOW_MS = 90 * DAY_MS
        const val HALF_LIFE_MS = 14 * DAY_MS
        const val CREDIT_LIMIT = 60
        const val FOLLOWS_WAIT_MS = 700L
        const val FRESH_WINDOW_SECONDS = 14L * 24 * 60 * 60
        const val RAIL_SIZE = 16
    }
}
