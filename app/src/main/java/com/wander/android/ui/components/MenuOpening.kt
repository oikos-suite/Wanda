package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.data.model.UnifiedTrack

/**
 * Whether a menu opens as the arc over its lifted row or straight as the sheet, and what each
 * step hands to the next: "Everything" in the arc raises the sheet while the arc folds away.
 */
@Stable
internal class MenuOpening(val pressed: PressedRow?) {
    var arc by mutableStateOf(pressed != null)
        private set
    var sheet by mutableStateOf(pressed == null)
        private set

    fun more() {
        sheet = true
    }

    /** The arc has folded away; with no sheet up after it, the menu is closed. */
    fun arcClosed(onDismiss: () -> Unit) {
        arc = false
        if (!sheet) onDismiss()
    }
}

/** Claims the row long-pressed under [key], if one was, and starts the menu from there. */
@Composable
internal fun rememberMenuOpening(key: String): MenuOpening {
    val anchor = LocalTrackMenuAnchor.current
    return remember(key, anchor) { MenuOpening(anchor?.claim(key)) }
}

/** The key a row and its menu share: a track, an album and a playlist may share an id. */
internal val UnifiedTrack.menuKey: String get() = "track:$id"
internal val UnifiedAlbum.menuKey: String get() = "album:$id"
internal val UnifiedPlaylist.menuKey: String get() = "playlist:$id"
