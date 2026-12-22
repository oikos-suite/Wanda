package com.wander.android.core.database.dao

import androidx.room.Embedded
import com.wander.android.core.database.entity.TrackEntity

/**
 * One play, joined to the track it was: a day's page in History.
 *
 * Separate from [PlayedTrack]/[PendingScrobble]: those are narrow projections for a background
 * job, while this carries the whole [TrackEntity] a row needs to render (artwork, subtitle,
 * like state) plus the two columns that make it a *play* rather than a track. One row per play,
 * not deduplicated by track, as [HistoryDao.getRecentlyPlayedTracksFlow] is.
 */
data class HistoryTrackEntry(
    val historyId: Long,
    val playedAt: Long,
    @Embedded val track: TrackEntity
)
