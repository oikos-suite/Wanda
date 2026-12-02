package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack

/**
 * A long-press menu sheet's whole body, top to bottom — [header], the tiles, the place row, then
 * "More" with [info] last — scrolling when a long "More" outgrows the screen.
 */
@Composable
internal fun MenuSheetBody(menu: TrackMenu, info: MenuInfo?, header: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
    ) {
        header()
        if (menu.tiles.isNotEmpty()) TrackMenuTiles(menu.tiles)
        if (menu.place.isNotEmpty()) TrackMenuPlace(menu.place)
        if (menu.more.isNotEmpty() || info != null) TrackMenuMore(menu.more, info)
    }
}

/** A track's menu sheet, its details folded last under "More". */
@Composable
internal fun TrackMenuSheetBody(menu: TrackMenu, track: UnifiedTrack, liked: Boolean, onToggleLike: (() -> Unit)?) {
    MenuSheetBody(menu, trackInfo(track)) {
        TrackMenuHeader(track = track, links = menu.links, liked = liked, onToggleLike = onToggleLike)
    }
}
