package com.wander.android.ui.screens.search

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import com.wander.android.data.model.UnifiedPlaylist
import com.wander.android.ui.components.flatListItem
import com.wander.android.ui.components.playlistArtKey
import com.wander.android.ui.screens.library.PlaylistRow

/** The playlists a search matched, your library's first, then the backends', as rows. */
internal fun LazyListScope.playlistRows(playlists: List<UnifiedPlaylist>, onOpenPlaylist: (String) -> Unit) {
    itemsIndexed(
        items = playlists,
        key = { _, playlist -> "playlist_${playlist.id}" },
        contentType = { _, _ -> "playlist" }
    ) { index, playlist ->
        PlaylistRow(
            playlist = playlist,
            index = index,
            onClick = { onOpenPlaylist(playlist.id) },
            sharedKey = playlistArtKey(playlist.id),
            modifier = Modifier.animateItem().flatListItem()
        )
    }
}
