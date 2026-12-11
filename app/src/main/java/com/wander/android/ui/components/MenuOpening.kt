package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack

/**
 * Claims the row long-pressed under [key], if one was, for the menu's cover to fly from; null when
 * the menu was opened some other way, a ⋯ or the player, and the cover simply rises with the sheet.
 */
@Composable
internal fun rememberPressedRow(key: String): PressedRow? {
    val anchor = LocalTrackMenuAnchor.current
    return remember(key, anchor) { anchor?.claim(key) }
}

/** The key a row and its menu share: a track, an album and a playlist may share an id. */
internal val UnifiedTrack.menuKey: String get() = "track:$id"
internal val UnifiedAlbum.menuKey: String get() = "album:$id"
internal val UnifiedPlaylist.menuKey: String get() = "playlist:$id"
