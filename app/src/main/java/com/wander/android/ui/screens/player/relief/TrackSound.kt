package com.wander.android.ui.screens.player.relief

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.model.Refrain
import com.wander.android.data.model.TrackRelief
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.syncType
import com.wander.android.data.repository.Refrains
import com.wander.android.ui.screens.player.LyricsOffsetViewModel
import com.wander.android.ui.screens.player.NowPlayingViewModel

/** What the player knows of how the playing track goes: its loudness and its refrains. */
@Immutable
internal class TrackSound(
    /** Null until it is measured. */
    val shape: TrackRelief?,
    val refrains: List<Refrain>,
    /** Whether the seek bar is to be drawn as the shape. */
    val isBarRelief: Boolean,
    /** Asks for the shape to be measured, for a listener who has shown an interest in it. */
    val onMeasure: () -> Unit
)

/**
 * The refrains come from the lyrics the player already loaded, with the track's timing correction,
 * so this never asks anyone for lyrics; a track without synced ones has no refrains.
 */
@Composable
internal fun rememberTrackSound(viewModel: NowPlayingViewModel, track: UnifiedTrack, durationMs: Long): TrackSound {
    val reliefViewModel: TrackReliefViewModel = hiltViewModel()
    val isBarRelief by reliefViewModel.enabled.collectAsStateWithLifecycle()
    val shape by remember(reliefViewModel, track.id) { reliefViewModel.shape(track.id) }
        .collectAsStateWithLifecycle(initialValue = null)
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val offsetViewModel: LyricsOffsetViewModel = hiltViewModel()
    val offsets by offsetViewModel.offsets.collectAsStateWithLifecycle()
    val offsetMs = offsets[track.id] ?: 0L
    val measured = shape.takeUnless { track.isLive }
    return remember(measured, lyrics, offsetMs, durationMs, isBarRelief) {
        val refrains = refrainsIn(lyrics, offsetMs, durationMs)
        TrackSound(measured?.copy(refrains = refrains), refrains, isBarRelief) { reliefViewModel.measure(track.id) }
    }
}

private fun refrainsIn(lyrics: LyricsState, offsetMs: Long, durationMs: Long): List<Refrain> =
    if (lyrics is LyricsState.Present && lyrics.syncType() != LyricsSyncType.NONE && durationMs > 0L) {
        Refrains.of(lyrics.lyrics.lines, offsetMs, durationMs)
    } else {
        emptyList()
    }
