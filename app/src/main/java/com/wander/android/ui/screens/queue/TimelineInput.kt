package com.wander.android.ui.screens.queue

import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.UnifiedTrack

/** What the timeline is drawn from, and where its stop line goes. Built once per drawer frame. */
internal class TimelineInput(
    val state: PlaybackState,
    val entries: List<QueueEntry>,
    val playerConnection: PlayerConnection,
    val timer: SleepTimerState,
    /** Stop after this track, or, with null, take down a stop line set here. */
    val onStopAfter: (UnifiedTrack?) -> Unit
)
