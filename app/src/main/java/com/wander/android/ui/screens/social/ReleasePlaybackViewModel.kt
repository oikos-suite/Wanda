package com.wander.android.ui.screens.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.model.ArtistRelease
import com.wander.android.data.model.ReleaseKind
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.LinkRepository
import com.wander.android.data.repository.ListenAlongResolver
import com.wander.android.data.repository.MusicRepository
import com.wander.android.data.repository.UniversalAlbumLink
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Plays a new release from the Activity list.
 *
 * A release is known by its title and artist, so it is found the way a shared link is: your own
 * library first, then the streaming sources, a real match required. A single plays as the song it is
 * and an album from its first track. Nothing found is said aloud with [play]'s message instead of
 * playing the nearest thing.
 */
@HiltViewModel
internal class ReleasePlaybackViewModel @Inject constructor(
    private val resolver: ListenAlongResolver,
    private val links: LinkRepository,
    private val music: MusicRepository,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    private val _resolving = MutableStateFlow<String?>(null)

    /** The release being looked for, so its row can show it is working. */
    val resolving: StateFlow<String?> = _resolving.asStateFlow()

    fun play(release: ArtistRelease, notFound: String) {
        _resolving.value = release.id
        viewModelScope.launch {
            val tracks = tracksOf(release)
            _resolving.value = null
            if (tracks.isEmpty()) playerConnection.notify(notFound) else playerConnection.play(tracks)
        }
    }

    private suspend fun tracksOf(release: ArtistRelease): List<UnifiedTrack> {
        if (release.kind == ReleaseKind.SINGLE) {
            resolver.resolve(release.title, release.artist)?.let { return listOf(it.track) }
        }
        val link = UniversalAlbumLink(release.title, release.artist, year = release.releasedOn.year)
        val album = links.resolveAlbum(link).getOrNull() ?: return emptyList()
        return music.getAlbumTracks(album).getOrNull().orEmpty()
    }
}
