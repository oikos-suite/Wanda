package com.wander.android.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.ui.graphics.vector.ImageVector
import com.wander.android.R
import com.wander.android.ui.screens.library.LibraryFilter
import com.wander.android.ui.screens.library.LibraryTab

/**
 * Where a long press on one of the dock's buttons goes without passing through its page first:
 * a section of the Library, or a page off Friends. [tab] and [filter] say where in the Library;
 * [route] which page off Friends.
 */
enum class DockShortcut(
    @StringRes val label: Int,
    val icon: ImageVector,
    val parent: DockItem,
    val tab: LibraryTab? = null,
    val filter: LibraryFilter? = null,
    val route: String? = null
) {
    PLAYLISTS(
        R.string.library_tab_playlists,
        Icons.AutoMirrored.Rounded.QueueMusic,
        DockItem.LIBRARY,
        LibraryTab.PLAYLISTS
    ),
    ALBUMS(R.string.library_tab_albums, Icons.Rounded.Album, DockItem.LIBRARY, LibraryTab.ALBUMS),
    ARTISTS(R.string.library_tab_artists, Icons.Rounded.Mic, DockItem.LIBRARY, LibraryTab.ARTISTS),
    LIKED(
        R.string.dock_shortcut_liked,
        Icons.Rounded.Favorite,
        DockItem.LIBRARY,
        LibraryTab.TRACKS,
        LibraryFilter.LIKED
    ),
    OFFLINE(
        R.string.library_filter_offline,
        Icons.Rounded.OfflinePin,
        DockItem.LIBRARY,
        LibraryTab.TRACKS,
        LibraryFilter.OFFLINE
    ),
    MESSAGES(R.string.inbox_title, Icons.Rounded.Forum, DockItem.FRIENDS, route = Routes.inbox()),
    ACTIVITY(R.string.common_activity, Icons.Rounded.Notifications, DockItem.FRIENDS, route = Routes.ACTIVITY),
    JAM(R.string.action_jam, Icons.Rounded.Groups, DockItem.FRIENDS, route = Routes.jam()),
    MY_PROFILE(R.string.common_my_profile, Icons.Rounded.AccountCircle, DockItem.FRIENDS, route = Routes.MY_PROFILE);

    companion object {
        /** [item]'s shortcuts, leaving out a Library section the user has hidden. */
        fun of(item: DockItem, libraryTabs: List<LibraryTab>): List<DockShortcut> =
            entries.filter { it.parent == item && (it.tab == null || it.tab in libraryTabs) }
    }
}
