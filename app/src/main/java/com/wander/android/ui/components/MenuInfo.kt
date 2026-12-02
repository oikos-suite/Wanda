package com.wander.android.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.nameRes

/**
 * What a menu holds about its subject beyond what it does with it: a line saying what is there at
 * a glance, and the [content] that opens under it.
 */
internal class MenuInfo(val summary: String, val content: @Composable () -> Unit)

/** A track's details: "3:42 · FLAC · Navidrome", opening on the full page of them. */
@Composable
internal fun trackInfo(track: UnifiedTrack): MenuInfo = MenuInfo(infoSummary(track)) {
    TrackInfoPage(track, modifier = Modifier.padding(top = 4.dp))
}

/** "3:42 · FLAC · Navidrome": what the details hold, at a glance, before they are opened. */
@Composable
private fun infoSummary(track: UnifiedTrack): String = listOfNotNull(
    track.durationFormatted.takeIf { track.durationMs > 0 },
    track.audioQualityLabel,
    stringResource(track.source.nameRes)
).joinToString(" · ")
