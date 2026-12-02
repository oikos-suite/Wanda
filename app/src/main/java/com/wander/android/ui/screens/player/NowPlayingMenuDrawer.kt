package com.wander.android.ui.screens.player

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.MenuSheetBody
import com.wander.android.ui.components.TrackMenuHeader
import com.wander.android.ui.components.WandaSheet
import com.wander.android.ui.components.trackInfo

/**
 * The Now Playing screen's ⋮ menu: the same menu as a track's long press — the heart, the artist
 * and the album in the header, one row of tiles, the rest under "More", the track's details last —
 * with the player's own settings in it. See [buildPlayerMenu] for what goes where.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NowPlayingMenuDrawer(
    track: UnifiedTrack,
    isLiked: Boolean,
    isRadioMode: Boolean,
    queueSize: Int,
    canSwitchSource: Boolean,
    canShare: Boolean,
    canAddToPlaylist: Boolean,
    hasMultipleAudioTracks: Boolean,
    isSleepTimerOn: Boolean,
    onOpenSleepTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleRadio: () -> Unit,
    onOpenSpeedPitch: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleLike: () -> Unit,
    onShare: (() -> Unit)?,
    onOpenSourcePicker: (() -> Unit)?,
    onOpenAudioTrackPicker: (() -> Unit)?,
    onOpenChapters: (() -> Unit)?,
    onOpenTranscript: (() -> Unit)?,
    onOpenArtist: ((String) -> Unit)?,
    onOpenAlbum: (() -> Unit)?,
    onJamAction: (() -> Unit)?,
    equalizerIntent: Intent?,
    onDismiss: () -> Unit
) {
    // The panel is documented as started for a result; nothing in that result is needed here.
    val equalizerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    val actions = PlayerMenuActions(
        onOpenQueue = onOpenQueue,
        onToggleRadio = onToggleRadio,
        onOpenSleepTimer = onOpenSleepTimer,
        onOpenSpeedPitch = onOpenSpeedPitch,
        onAddToQueue = onAddToQueue,
        onAddToPlaylist = onAddToPlaylist.takeIf { canAddToPlaylist },
        onShare = onShare?.takeIf { canShare },
        // Only when an equalizer is installed to open: no entry beats one that does nothing.
        onOpenEqualizer = equalizerIntent?.let { intent -> { equalizerLauncher.launch(intent) } },
        onOpenChapters = onOpenChapters,
        onOpenTranscript = onOpenTranscript,
        onOpenSourcePicker = onOpenSourcePicker?.takeIf { canSwitchSource },
        onOpenAudioTrackPicker = onOpenAudioTrackPicker?.takeIf { hasMultipleAudioTracks },
        onJamAction = onJamAction,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum
    )
    val text = playerMenuText(queueSize)
    WandaSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { animatedDismiss ->
        val menu = buildPlayerMenu(track, PlayerMenuState(isRadioMode, isSleepTimerOn), text, actions, animatedDismiss)
        MenuSheetBody(menu, trackInfo(track)) {
            TrackMenuHeader(track = track, links = menu.links, liked = isLiked, onToggleLike = onToggleLike)
        }
    }
}

@Composable
private fun playerMenuText(queueSize: Int): PlayerMenuText {
    val queue = stringResource(R.string.action_queue)
    return PlayerMenuText(
        queue = if (queueSize > 0) "$queue ($queueSize)" else queue,
        radio = stringResource(R.string.menu_radio),
        sleepTimer = stringResource(R.string.sleep_timer),
        speed = stringResource(R.string.action_speed_and_pitch),
        addToQueue = stringResource(R.string.action_add_to_queue),
        addToPlaylist = stringResource(R.string.action_add_to_playlist),
        share = stringResource(R.string.action_share),
        equalizer = stringResource(R.string.player_equalizer),
        chapters = stringResource(R.string.chapters_title),
        transcript = stringResource(R.string.transcript_title),
        source = stringResource(R.string.action_switch_source),
        audioLanguage = stringResource(R.string.action_audio_language),
        jam = stringResource(R.string.action_add_to_jam)
    )
}
