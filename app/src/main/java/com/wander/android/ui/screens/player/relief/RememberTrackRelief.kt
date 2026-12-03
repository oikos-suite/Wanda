package com.wander.android.ui.screens.player.relief

import androidx.compose.runtime.Composable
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

/**
 * The playing track's relief for the seek bar, or null for the ordinary bar: the relief is off, the
 * track is a live stream, or its shape is not measured yet.
 *
 * The refrains come from the lyrics the player already loaded, with the track's timing correction,
 * so turning this on never asks anyone for lyrics; a track without synced ones has no refrains.
 */
@Composable
internal fun rememberTrackRelief(
    viewModel: NowPlayingViewModel,
    track: UnifiedTrack,
    durationMs: Long
): TrackRelief? {
    val reliefViewModel: TrackReliefViewModel = hiltViewModel()
    val shape by remember(reliefViewModel, track.id) { reliefViewModel.shape(track.id) }
        .collectAsStateWithLifecycle(initialValue = null)
    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val offsetViewModel: LyricsOffsetViewModel = hiltViewModel()
    val offsets by offsetViewModel.offsets.collectAsStateWithLifecycle()
    val offsetMs = offsets[track.id] ?: 0L
    val measured = shape.takeUnless { track.isLive }
    return remember(measured, lyrics, offsetMs, durationMs) {
        measured?.copy(refrains = refrainsIn(lyrics, offsetMs, durationMs))
    }
}

private fun refrainsIn(lyrics: LyricsState, offsetMs: Long, durationMs: Long): List<Refrain> =
    if (lyrics is LyricsState.Present && lyrics.syncType() != LyricsSyncType.NONE && durationMs > 0L) {
        Refrains.of(lyrics.lyrics.lines, offsetMs, durationMs)
    } else {
        emptyList()
    }
