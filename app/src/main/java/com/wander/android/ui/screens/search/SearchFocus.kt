package com.wander.android.ui.screens.search

import androidx.annotation.StringRes
import com.wander.android.R
import com.wander.android.data.model.SearchKind

/**
 * What a search is for: everything, one part of the music it finds, or a kind only some sources
 * have. Moving between the parts of the music asks nothing again, see [kind].
 */
internal enum class SearchFocus(@StringRes val label: Int, val kind: SearchKind = SearchKind.TRACKS) {
    ALL(R.string.common_all),
    SONGS(R.string.search_songs),
    ALBUMS(R.string.search_section_albums),
    ARTISTS(R.string.search_section_artists),
    PLAYLISTS(R.string.search_section_playlists),
    VIDEOS(R.string.search_kind_videos, SearchKind.VIDEOS),
    PODCASTS(R.string.search_kind_podcasts, SearchKind.EPISODES)
}
