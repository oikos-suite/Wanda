package com.wander.android.ui.screens.library

import androidx.annotation.StringRes
import com.wander.android.R

/**
 * The library's sections.
 *
 * History is deliberately not among them. It is not a *collection* — it is a log, it is never
 * curated, and it was costing a slot in a tab row that was already clipping its labels. It lives
 * behind an icon in the header instead, the way Settings does on Home.
 *
 * Podcasts is: spoken audio is resumed and finished rather than replayed, so mixed in with songs
 * it was only ever in the way of both.
 *
 * Liked, Offline and Followed are not sections but filters on one ([LibraryFilter]): Liked and
 * Offline narrow Tracks and combine, Followed narrows Artists. A section of its own for each was a
 * list of tracks that could not be the other two at once.
 *
 * Artists and Genres are the library regrouped, read from the tags its tracks already carry —
 * no source needs to support browsing by either.
 */
enum class LibraryTab(@StringRes val label: Int) {
    TRACKS(R.string.library_tab_tracks),
    ALBUMS(R.string.library_tab_albums),
    ARTISTS(R.string.library_tab_artists),
    GENRES(R.string.library_tab_genres),
    PLAYLISTS(R.string.library_tab_playlists),
    PODCASTS(R.string.library_tab_podcasts);

    companion object {
        /** What a Library nobody has customised shows. */
        val Default: List<LibraryTab> = entries
    }
}
