package com.wander.android.ui.screens.home.deck

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.replay.ReplayArchivist
import com.wander.android.data.replay.ReplayArtworkResolver
import com.wander.android.data.replay.ReplayAvailability
import com.wander.android.data.replay.ReplayRepository
import com.wander.android.data.repository.AgroSessionRepository
import com.wander.android.data.repository.HomeShelfRepository
import com.wander.android.data.repository.JamRepository
import com.wander.android.data.repository.MusicRepository
import com.wander.android.data.sources.agro.AgroHandoffState
import com.wander.android.data.sources.agro.FriendJam
import com.wander.android.ui.agro.isSameTrackAs
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/**
 * The cards of Home's stack that are not a shelf: another device's session, a friend's jam, the
 * last album in, the year's Replay. Each is absent rather than empty when it has nothing to say.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HomeDeckViewModel @Inject constructor(
    private val shelves: HomeShelfRepository,
    private val music: MusicRepository,
    private val sessions: AgroSessionRepository,
    private val jams: JamRepository,
    private val replay: ReplayRepository,
    private val replayArchive: ReplayArchivist,
    private val replayArtwork: ReplayArtworkResolver,
    private val player: PlayerConnection,
    private val storage: SecureStorage
) : ViewModel() {

    private val album = MutableStateFlow<HomeCard.NewAlbum?>(null)
    private val year = MutableStateFlow<HomeCard.Replay?>(null)
    private val openJams = MutableStateFlow<List<FriendJam>>(emptyList())

    /** The session "Not now" was said to. A new one, or the same track moved on, asks again. */
    private val declined = MutableStateFlow<String?>(null)

    private val resume: Flow<HomeCard.Resume?> = combine(
        sessions.latestSession,
        sessions.devices,
        player.state.map { it.currentTrack }.distinctUntilChanged { old, new -> old?.id == new?.id },
        declined
    ) { session, devices, here, no ->
        val device = devices.firstOrNull { it.deviceId == session?.deviceId }
        session
            ?.takeIf { it.identity != no && !it.isSameTrackAs(here) }
            ?.takeIf { device?.isOnline == true || it.isFresh(Instant.now()) }
            ?.let { HomeCard.Resume(it, device?.petname, it.artworkUrl, durationMs = 0L) }
    }.distinctUntilChanged().transformLatest { card ->
        emit(card)
        // A session carries neither its track's length nor, from Wander, a cover it could show.
        val found = card?.session?.let { music.resolveTrack(it.trackUri, it.trackTitle, it.artistName) }
        if (found != null) {
            emit(card.copy(artworkUrl = found.artworkUrl ?: card.artworkUrl, durationMs = found.durationMs))
        }
    }

    private val jam: Flow<HomeCard.LiveJam?> = combine(openJams, jams.jam) { open, mine ->
        open.maxByOrNull { it.members.size }?.takeIf { mine == null }?.let(HomeCard::LiveJam)
    }

    /** In the order the stack holds them. The lead shelf slots in after a session to resume. */
    val cards: StateFlow<List<HomeCard>> = combine(resume.onStart { emit(null) }, jam, album, year) { cards ->
        cards.filterNotNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), emptyList())

    private val _replaySummary = MutableStateFlow<ReplaySummary>(ReplaySummary.Loading)
    val replaySummary: StateFlow<ReplaySummary> = _replaySummary.asStateFlow()

    private val _isJoining = MutableStateFlow(false)
    val isJoining: StateFlow<Boolean> = _isJoining.asStateFlow()

    /** Read each time Home comes on screen, never on a timer. */
    fun refresh() {
        viewModelScope.launch {
            val since = System.currentTimeMillis() - FRESH_ALBUM_MS
            album.value = shelves.getFreshAlbum(since)?.let(HomeCard::NewAlbum)
        }
        viewModelScope.launch {
            year.value = ReplayAvailability.cardYear(LocalDate.now(), storage.hiddenReplayYear)
                ?.let { HomeCard.Replay(it, shelves.getMonthlyPlays(it)) }
        }
        if (storage.agroConfigured.value) {
            viewModelScope.launch {
                // A failed read keeps the last answer: the stack is no place to report a network.
                jams.friendJams()
                    .onSuccess { openJams.value = it }
                    .onFailure { Log.w(TAG, "Friends' jams could not be read: ${it.javaClass.simpleName}") }
            }
        }
    }

    fun decline(session: AgroHandoffState) {
        declined.value = session.identity
        sessions.dismiss(session)
    }

    /** Joins, then calls [onJoined]; a jam that ended meanwhile leaves the stack instead. */
    fun join(jam: FriendJam, onJoined: () -> Unit) {
        if (_isJoining.value) return
        _isJoining.value = true
        viewModelScope.launch {
            jams.joinFriendJam(jam.id)
                .onSuccess { onJoined() }
                .onFailure { refresh() }
            _isJoining.value = false
        }
    }

    fun play(tracks: List<UnifiedTrack>, index: Int = 0) = player.play(tracks, index)

    /** "Don't show again": this year's card goes, next year's comes as usual. */
    fun hideReplay(year: Int) {
        storage.hiddenReplayYear = year
        this.year.value = null
    }

    /** The year's album, artist and song, once its card is opened. */
    fun loadReplay(year: Int) {
        if (_replaySummary.value is ReplaySummary.Ready) return
        _replaySummary.value = ReplaySummary.Loading
        viewModelScope.launch {
            val report = replayArchive.saved(year) ?: replay.report(year).getOrElse { cause ->
                Log.w(TAG, "Replay for $year could not be read: ${cause.javaClass.simpleName}")
                _replaySummary.value = ReplaySummary.Failed
                return@launch
            }
            val covers = replayArtwork.resolve(report)
            _replaySummary.value = ReplaySummary.Ready(
                album = report.topAlbums.firstOrNull()?.let { ReplaySummary.Top(it.name, covers.albums[it.name]) },
                artist = report.topArtists.firstOrNull()?.let { ReplaySummary.Top(it.name, covers.artists[it.name]) },
                track = report.topTracks.firstOrNull()?.let { ReplaySummary.Top(it.name, covers.tracks[it.name]) }
            )
        }
    }

    private companion object {
        const val TAG = "HomeDeck"
        const val STOP_AFTER_MS = 5_000L

        /** An album is news for a month. */
        const val FRESH_ALBUM_MS = 30L * 24 * 60 * 60 * 1_000
    }
}

private val AgroHandoffState.identity get() = "$deviceId|$trackUri"

/** Left off within the last day. Older than that, it is found under the header's devices button. */
private fun AgroHandoffState.isFresh(now: Instant): Boolean {
    val at = runCatching { Instant.parse(updatedAt) }.getOrNull() ?: return false
    return at.isAfter(now.minusSeconds(SESSION_FRESH_SECONDS))
}

private const val SESSION_FRESH_SECONDS = 24 * 60 * 60L
