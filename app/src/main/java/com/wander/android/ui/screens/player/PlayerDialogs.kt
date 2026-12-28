package com.wander.android.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.database.entity.EpisodeExtrasEntity
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.artistIdFor
import com.wander.android.ui.components.AddToPlaylistController
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.screens.social.JamViewModel

/** What the player's menu leads to, over the player. */
internal enum class PlayerDialog { SOURCES, AUDIO_TRACKS, SPEED, SLEEP, CHAPTERS, TRANSCRIPT }

/** The menu, and what it leads to: that comes up while the menu is still on its way down. */
@Stable
internal class PlayerDialogs {
    var isMenuUp by mutableStateOf(false)
    var up by mutableStateOf<PlayerDialog?>(null)
}

@Composable
internal fun rememberPlayerDialogs(): PlayerDialogs = remember { PlayerDialogs() }

@Composable
internal fun PlayerDialogHost(
    dialogs: PlayerDialogs,
    state: PlaybackState,
    track: UnifiedTrack,
    playerConnection: PlayerConnection,
    viewModel: NowPlayingViewModel,
    onOpenQueue: () -> Unit,
    onOpenArtist: ((String, String?) -> Unit)?,
    onOpenAlbum: ((String) -> Unit)?
) {
    val extrasViewModel: EpisodeExtrasViewModel = hiltViewModel()
    val episodeExtras by remember(track.id) { extrasViewModel.extras(track.id) }
        .collectAsStateWithLifecycle(initialValue = null)
    val sleepTimer by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val addToPlaylist = AddToPlaylistHost()
    val close: () -> Unit = { dialogs.up = null }

    if (dialogs.isMenuUp) {
        PlayerMenu(
            dialogs, state, track, playerConnection, viewModel,
            episodeExtras, sleepTimer, addToPlaylist, onOpenQueue, onOpenArtist, onOpenAlbum
        )
    }

    when (dialogs.up) {
        PlayerDialog.SOURCES -> SourcePicker(track, playerConnection, viewModel, close)
        PlayerDialog.AUDIO_TRACKS -> AudioTrackPickerDialog(
            audioTracks = state.audioTracks,
            onSelect = { picked ->
                viewModel.setPreferredAudioLanguage(picked.language)
                close()
            },
            onDismiss = close
        )
        PlayerDialog.SPEED -> {
            val speedAndPitch by playerConnection.speedAndPitch.collectAsStateWithLifecycle()
            SpeedPitchPopup(
                value = speedAndPitch,
                onChange = { playerConnection.setSpeedAndPitch(it.speed, it.pitch) },
                onDismiss = close
            )
        }
        PlayerDialog.SLEEP ->
            SleepTimerSheet(sleepTimer, isEpisode = track.isEpisode, viewModel.sleepTimerActions, onDismiss = close)
        PlayerDialog.CHAPTERS -> EpisodePanels(EpisodePanel.CHAPTERS, episodeExtras, playerConnection, close)
        PlayerDialog.TRANSCRIPT -> EpisodePanels(EpisodePanel.TRANSCRIPT, episodeExtras, playerConnection, close)
        null -> Unit
    }
}

@Composable
private fun PlayerMenu(
    dialogs: PlayerDialogs,
    state: PlaybackState,
    track: UnifiedTrack,
    playerConnection: PlayerConnection,
    viewModel: NowPlayingViewModel,
    episodeExtras: EpisodeExtrasEntity?,
    sleepTimer: SleepTimerState,
    addToPlaylist: AddToPlaylistController,
    onOpenQueue: () -> Unit,
    onOpenArtist: ((String, String?) -> Unit)?,
    onOpenAlbum: ((String) -> Unit)?
) {
    val likedTrackIds by viewModel.likedTrackIds.collectAsStateWithLifecycle()
    val jam by viewModel.jam.collectAsStateWithLifecycle()
    val jamViewModel: JamViewModel = hiltViewModel()
    val canSwitchSource = viewModel.canSwitchSource(track, state.durationMs)
    val canShare = viewModel.canShare(track)
    val hasAudioTracks = state.audioTracks.size > 1
    fun opens(dialog: PlayerDialog): () -> Unit = { dialogs.up = dialog }
    NowPlayingMenuDrawer(
        track = track,
        isLiked = track.id in likedTrackIds,
        isRadioMode = state.isRadioMode,
        queueSize = state.queue.size,
        canSwitchSource = canSwitchSource,
        canShare = canShare,
        canAddToPlaylist = addToPlaylist.canAdd(track),
        hasMultipleAudioTracks = hasAudioTracks,
        isSleepTimerOn = sleepTimer != SleepTimerState.Off,
        onOpenSleepTimer = opens(PlayerDialog.SLEEP),
        onOpenQueue = onOpenQueue,
        onAddToPlaylist = { addToPlaylist.open(track) },
        onToggleRadio = playerConnection::toggleRadio,
        onOpenSpeedPitch = opens(PlayerDialog.SPEED),
        onAddToQueue = { playerConnection.addToQueue(listOf(track)) },
        onToggleLike = { viewModel.toggleLike(track) },
        onShare = { viewModel.share(track) }.takeIf { canShare },
        onOpenSourcePicker = {
            dialogs.up = PlayerDialog.SOURCES
            viewModel.findRenditions(track, state.durationMs)
        }.takeIf { canSwitchSource },
        onOpenAudioTrackPicker = opens(PlayerDialog.AUDIO_TRACKS).takeIf { hasAudioTracks },
        onOpenChapters = opens(PlayerDialog.CHAPTERS).takeIf { episodeExtras?.chaptersUrl != null },
        onOpenTranscript = opens(PlayerDialog.TRANSCRIPT).takeIf { episodeExtras?.transcriptUrl != null },
        onOpenArtist = onOpenArtist?.let { open -> { name -> open(name, track.artistIdFor(name)) } },
        onOpenAlbum = track.albumId?.let { albumId -> onOpenAlbum?.let { open -> { open(albumId) } } },
        onJamAction = jam?.let { { jamViewModel.suggest(track) } },
        equalizerIntent = viewModel.equalizerIntent(),
        onDismiss = { dialogs.isMenuUp = false }
    )
}

@Composable
private fun SourcePicker(
    track: UnifiedTrack,
    playerConnection: PlayerConnection,
    viewModel: NowPlayingViewModel,
    onClose: () -> Unit
) {
    val renditions by viewModel.renditions.collectAsStateWithLifecycle()
    val isFindingRenditions by viewModel.isFindingRenditions.collectAsStateWithLifecycle()
    SourcePickerDialog(
        current = track,
        renditions = renditions,
        isSearching = isFindingRenditions,
        onSelect = { rendition ->
            // Read at the moment of the swap, not when the picker opened: the song has been playing
            // the whole time the search was running.
            viewModel.playFrom(rendition, playerConnection.currentPositionMs() ?: 0L)
            onClose()
            viewModel.clearRenditions()
        },
        onDismiss = {
            onClose()
            viewModel.clearRenditions()
        }
    )
}
