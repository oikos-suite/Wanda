package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack

/**
 * A long-press menu sheet's whole body, top to bottom — [header], the tiles, the place row, then
 * "More" with [info] last. The header stays put, so the cover the sheet flies into it never
 * scrolls away; the rest scrolls under it when a long "More" outgrows the screen.
 */
@Composable
internal fun ColumnScope.MenuSheetBody(menu: TrackMenu, info: MenuInfo?, header: @Composable () -> Unit) {
    header()
    Column(
        verticalArrangement = Arrangement.spacedBy(MenuSectionGap),
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = MenuSectionGap)
            .navigationBarsPadding()
            .padding(bottom = 20.dp)
    ) {
        if (menu.tiles.isNotEmpty()) TrackMenuTiles(menu.tiles)
        if (menu.place.isNotEmpty()) TrackMenuPlace(menu.place)
        if (menu.more.isNotEmpty() || info != null) TrackMenuMore(menu.more, info)
    }
}

/** A track's menu sheet, its details folded last under "More". */
@Composable
internal fun ColumnScope.TrackMenuSheetBody(
    menu: TrackMenu,
    track: UnifiedTrack,
    liked: Boolean,
    onToggleLike: (() -> Unit)?
) {
    MenuSheetBody(menu, trackInfo(track)) {
        TrackMenuHeader(track = track, links = menu.links, liked = liked, onToggleLike = onToggleLike)
    }
}

/**
 * What the menu's buttons sit on: the sheet's own ink, faint, so the cover's glow shows through
 * them as it does through the sheet, in a light theme as in a dark one.
 */
internal fun ColorScheme.menuTint(alpha: Float = MENU_TINT): Color = onSurface.copy(alpha = alpha)

/** The room between the sheet's sections, as the mockup spaces them. */
internal val MenuSectionGap = 14.dp

private const val MENU_TINT = 0.08f
