package com.wander.android.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack

/** What a menu holds about its subject beyond what it does with it: the [content] that opens in place. */
internal class MenuInfo(val content: @Composable () -> Unit)

/** A track's details, opening on the full page of them. */
internal fun trackInfo(track: UnifiedTrack): MenuInfo = MenuInfo {
    TrackInfoPage(track, modifier = Modifier.padding(top = 4.dp))
}
