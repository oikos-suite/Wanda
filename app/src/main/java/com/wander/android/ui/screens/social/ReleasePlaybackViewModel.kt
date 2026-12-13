package com.wander.android.ui.screens.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.data.repository.ListenAlongResolver
import com.wander.android.data.sources.agro.AgroArtistRelease
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Plays a new release from the Activity list.
 *
 * The catalogue names a release rather than pointing at a file, so it is found the way a drop is:
 * your own library first, then YouTube Music, a real match required. Nothing found is said aloud
 * with [play]'s message instead of playing the nearest thing.
 */
@HiltViewModel
internal class ReleasePlaybackViewModel @Inject constructor(
    private val resolver: ListenAlongResolver,
    private val playerConnection: PlayerConnection
) : ViewModel() {

    private val _resolving = MutableStateFlow<String?>(null)

    /** The recording being looked for, so its row can show it is working. */
    val resolving: StateFlow<String?> = _resolving.asStateFlow()

    fun play(release: AgroArtistRelease, notFound: String) {
        val title = release.title ?: release.album ?: return
        _resolving.value = release.recordingId
        viewModelScope.launch {
            val resolved = resolver.resolve(title, release.artist)
            _resolving.value = null
            if (resolved == null) {
                playerConnection.notify(notFound)
            } else {
                playerConnection.play(listOf(resolved.track))
            }
        }
    }
}
